package com.gitupskill.security.ratelimit;

public record RateLimitDecision(
        boolean allowed,
        int limit,
        int remaining,
        long resetEpochSeconds,
        long retryAfterSeconds,
        boolean degraded) {

    public static RateLimitDecision allowed(int limit, int remaining, long resetEpochSeconds) {
        return new RateLimitDecision(true, limit, remaining, resetEpochSeconds, 0, false);
    }

    public static RateLimitDecision rejected(int limit, long resetEpochSeconds, long retryAfterSeconds) {
        return new RateLimitDecision(false, limit, 0, resetEpochSeconds, Math.max(1, retryAfterSeconds), false);
    }

    public static RateLimitDecision degradedAllow(int limit, long resetEpochSeconds) {
        return new RateLimitDecision(true, limit, limit, resetEpochSeconds, 0, true);
    }
}
