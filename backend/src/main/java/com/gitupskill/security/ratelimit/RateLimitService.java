package com.gitupskill.security.ratelimit;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.security.AuthenticatedUser;
import com.gitupskill.security.SecurityProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;

/**
 * Coordinates caller-level (authenticated user OR canonical IP) and
 * target-username rate limits with explicit store-outage handling.
 */
@Service
public class RateLimitService {

    private static final Logger log = LoggerFactory.getLogger(RateLimitService.class);

    private final RateLimitStore store;
    private final ClientIpResolver clientIpResolver;
    private final SecurityProperties properties;
    private final Clock clock;

    public RateLimitService(
            RateLimitStore store,
            ClientIpResolver clientIpResolver,
            SecurityProperties properties,
            Clock clock) {
        this.store = store;
        this.clientIpResolver = clientIpResolver;
        this.properties = properties;
        this.clock = clock;
    }

    public CallerQuotaResult consumeCallerQuota(HttpServletRequest request, AuthenticatedUser authenticatedUser) {
        var cfg = properties.getRateLimit();
        if (!cfg.isEnabled()) {
            long reset = clock.instant().getEpochSecond() + 60;
            return new CallerQuotaResult(
                    authenticatedUser != null ? RateLimitTier.AUTHENTICATED : RateLimitTier.ANONYMOUS,
                    RateLimitDecision.allowed(cfg.getAuthenticatedCapacity(), cfg.getAuthenticatedCapacity(), reset));
        }

        final RateLimitTier tier;
        final String key;
        final int capacity;
        final int refillPerMinute;

        // Always derive authenticated key from verified principal, never from caller-supplied tier headers.
        if (authenticatedUser != null) {
            tier = RateLimitTier.AUTHENTICATED;
            key = "user:" + authenticatedUser.subject();
            capacity = cfg.getAuthenticatedCapacity();
            refillPerMinute = cfg.getAuthenticatedRefillPerMinute();
        } else {
            tier = RateLimitTier.ANONYMOUS;
            key = "ip:" + clientIpResolver.resolveCanonicalKey(request);
            capacity = cfg.getAnonymousCapacity();
            refillPerMinute = cfg.getAnonymousRefillPerMinute();
        }

        RateLimitDecision decision = executeWithOutagePolicy(key, capacity, refillPerMinute);
        return new CallerQuotaResult(tier, decision);
    }

    public RateLimitDecision consumeTargetUsernameQuota(GitHubUsername username) {
        var cfg = properties.getRateLimit();
        if (!cfg.isEnabled()) {
            long reset = clock.instant().getEpochSecond() + 60;
            return RateLimitDecision.allowed(
                    cfg.getTargetUsernameCapacity(), cfg.getTargetUsernameCapacity(), reset);
        }

        String key = "target:" + username.canonical();
        RateLimitDecision decision = executeWithOutagePolicy(
                key, cfg.getTargetUsernameCapacity(), cfg.getTargetUsernameRefillPerMinute());
        if (!decision.allowed()) {
            throw new RateLimitExceededException(decision, "target_username");
        }
        return decision;
    }

    private RateLimitDecision executeWithOutagePolicy(String key, int capacity, int refillPerMinute) {
        try {
            return store.tryConsume(key, capacity, refillPerMinute);
        } catch (RuntimeException ex) {
            log.warn("Rate limit store failure errorClass={} failClosed={}",
                    ex.getClass().getSimpleName(), properties.getRateLimit().isFailClosed());
            long reset = clock.instant().getEpochSecond() + 60;
            if (properties.getRateLimit().isFailClosed()) {
                return RateLimitDecision.rejected(capacity, reset, 5);
            }
            return RateLimitDecision.degradedAllow(capacity, reset);
        }
    }

    public record CallerQuotaResult(RateLimitTier tier, RateLimitDecision decision) {
    }
}
