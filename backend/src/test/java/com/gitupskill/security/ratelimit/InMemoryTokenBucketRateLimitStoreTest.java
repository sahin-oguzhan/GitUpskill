package com.gitupskill.security.ratelimit;

import com.gitupskill.security.SecurityProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryTokenBucketRateLimitStoreTest {

    @Test
    void refillsDeterministicallyAndReportsAccurateRetryAfter() {
        MutableClock clock = new MutableClock(Instant.parse("2026-11-29T12:00:00Z"));
        SecurityProperties properties = new SecurityProperties();
        InMemoryTokenBucketRateLimitStore store = new InMemoryTokenBucketRateLimitStore(properties, clock);

        // 2 tokens per minute => 1 token every 30 seconds
        RateLimitDecision first = store.tryConsume("ip:203.0.113.10", 2, 2);
        RateLimitDecision second = store.tryConsume("ip:203.0.113.10", 2, 2);
        RateLimitDecision third = store.tryConsume("ip:203.0.113.10", 2, 2);

        assertThat(first.allowed()).isTrue();
        assertThat(first.remaining()).isEqualTo(1);
        assertThat(second.allowed()).isTrue();
        assertThat(second.remaining()).isEqualTo(0);
        assertThat(third.allowed()).isFalse();
        assertThat(third.retryAfterSeconds()).isEqualTo(30L);

        // Advance 20 seconds -> still rejected with 10s Retry-After (not hardcoded 60s!)
        clock.advanceSeconds(20);
        RateLimitDecision stillRejected = store.tryConsume("ip:203.0.113.10", 2, 2);
        assertThat(stillRejected.allowed()).isFalse();
        assertThat(stillRejected.retryAfterSeconds()).isEqualTo(10L);

        // Advance another 10 seconds -> 1 token refilled
        clock.advanceSeconds(10);
        RateLimitDecision allowedAgain = store.tryConsume("ip:203.0.113.10", 2, 2);
        assertThat(allowedAgain.allowed()).isTrue();
    }

    @Test
    void enforcesExactCapacityUnderConcurrentRequests() throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-11-29T12:00:00Z"));
        SecurityProperties properties = new SecurityProperties();
        InMemoryTokenBucketRateLimitStore store = new InMemoryTokenBucketRateLimitStore(properties, clock);

        int capacity = 10;
        int totalRequests = 30;
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Callable<RateLimitDecision>> tasks = new ArrayList<>();
            for (int i = 0; i < totalRequests; i++) {
                tasks.add(() -> store.tryConsume("ip:concurrent", capacity, 10));
            }
            List<Future<RateLimitDecision>> results = executor.invokeAll(tasks);
            long allowedCount = 0;
            for (Future<RateLimitDecision> f : results) {
                if (f.get().allowed()) {
                    allowedCount++;
                }
            }
            assertThat(allowedCount).isEqualTo(capacity);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void handlesRateLimitStoreOutageAccordingToPolicy() {
        RateLimitStore failingStore = new RateLimitStore() {
            @Override
            public RateLimitDecision tryConsume(String bucketKey, int capacity, int refillTokensPerMinute) {
                throw new RuntimeException("Simulated store outage");
            }

            @Override
            public void clear() {
            }
        };

        SecurityProperties properties = new SecurityProperties();
        properties.getRateLimit().setFailClosed(false);
        ClientIpResolver resolver = new ClientIpResolver(properties);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneOffset.UTC);

        RateLimitService failOpenService = new RateLimitService(failingStore, resolver, properties, fixedClock);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.77");

        RateLimitDecision degraded = failOpenService.consumeCallerQuota(request, null).decision();
        assertThat(degraded.allowed()).isTrue();
        assertThat(degraded.degraded()).isTrue();

        properties.getRateLimit().setFailClosed(true);
        RateLimitDecision failClosedDecision = failOpenService.consumeCallerQuota(request, null).decision();
        assertThat(failClosedDecision.allowed()).isFalse();
        assertThat(failClosedDecision.retryAfterSeconds()).isGreaterThanOrEqualTo(1L);
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        void advanceSeconds(long seconds) {
            this.current = this.current.plusSeconds(seconds);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}
