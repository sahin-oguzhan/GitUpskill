package com.techtree.scan.api;

public record ScanValidationResponse(
        String githubUsername,
        String canonicalUsername,
        String authMode,
        String rateLimitTier,
        String status) {
}
