package com.gitupskill.security.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.gitupskill.security.SecurityProperties;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

/**
 * Bounded per-process token bucket store using Caffeine eviction and per-bucket
 * atomic synchronization with exact Retry-After and reset calculation.
 */
@Component
public class InMemoryTokenBucketRateLimitStore implements RateLimitStore {

    private static final double NANOS_PER_MINUTE = 60_000_000_000.0;
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    private final Clock clock;
    private final Cache<String, TokenBucket> buckets;

    public InMemoryTokenBucketRateLimitStore(SecurityProperties properties, Clock clock) {
        this.clock = clock;
        this.buckets = Caffeine.newBuilder()
                .maximumSize(Math.max(1_000, properties.getRateLimit().getMaxBuckets()))
                .expireAfterAccess(Duration.ofMinutes(15))
                .build();
    }

    @Override
    public RateLimitDecision tryConsume(String bucketKey, int capacity, int refillTokensPerMinute) {
        long nowNanos = currentInstantNanos();
        TokenBucket bucket = buckets.get(bucketKey, k -> new TokenBucket(capacity, nowNanos));
        return bucket.tryConsume(capacity, refillTokensPerMinute, nowNanos);
    }

    @Override
    public void clear() {
        buckets.invalidateAll();
    }

    private long currentInstantNanos() {
        var now = clock.instant();
        return now.getEpochSecond() * 1_000_000_000L + now.getNano();
    }

    private static final class TokenBucket {
        private double tokens;
        private long lastRefillNanos;

        private TokenBucket(int initialTokens, long nowNanos) {
            this.tokens = initialTokens;
            this.lastRefillNanos = nowNanos;
        }

        synchronized RateLimitDecision tryConsume(int capacity, int refillTokensPerMinute, long nowNanos) {
            double tokensPerNano = refillTokensPerMinute / NANOS_PER_MINUTE;
            if (nowNanos > lastRefillNanos) {
                double elapsedNanos = (double) (nowNanos - lastRefillNanos);
                tokens = Math.min(capacity, tokens + (elapsedNanos * tokensPerNano));
                lastRefillNanos = nowNanos;
            } else if (tokens > capacity) {
                tokens = capacity;
            }

            long nowEpochSeconds = nowNanos / 1_000_000_000L;

            if (tokens >= 1.0) {
                tokens -= 1.0;
                int remaining = (int) Math.floor(tokens);
                double missingToFull = Math.max(0.0, capacity - tokens);
                long secondsToFull = (long) Math.ceil((missingToFull / tokensPerNano) / NANOS_PER_SECOND);
                return RateLimitDecision.allowed(capacity, remaining, nowEpochSeconds + Math.max(1, secondsToFull));
            }

            double deficit = 1.0 - tokens;
            long retryAfterSeconds = Math.max(1L, (long) Math.ceil((deficit / tokensPerNano) / NANOS_PER_SECOND));
            return RateLimitDecision.rejected(capacity, nowEpochSeconds + retryAfterSeconds, retryAfterSeconds);
        }
    }
}
