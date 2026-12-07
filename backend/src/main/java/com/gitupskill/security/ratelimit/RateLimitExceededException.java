package com.gitupskill.security.ratelimit;

public class RateLimitExceededException extends RuntimeException {

    private final RateLimitDecision decision;
    private final String scope;

    public RateLimitExceededException(RateLimitDecision decision, String scope) {
        super("Rate limit exceeded for scope: " + scope);
        this.decision = decision;
        this.scope = scope;
    }

    public RateLimitDecision decision() {
        return decision;
    }

    public String scope() {
        return scope;
    }
}
