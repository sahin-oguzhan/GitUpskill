package com.gitupskill.security.ratelimit;

/**
 * Pluggable atomic rate-limit counter store.
 * Default implementation is bounded in-memory per process; multi-replica clusters
 * can swap in a distributed Redis/Lua atomic store implementing this contract.
 */
public interface RateLimitStore {

    RateLimitDecision tryConsume(String bucketKey, int capacity, int refillTokensPerMinute);

    void clear();
}
