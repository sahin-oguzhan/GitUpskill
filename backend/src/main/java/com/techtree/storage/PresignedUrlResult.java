package com.techtree.storage;

import java.time.Instant;
import java.util.Map;

public record PresignedUrlResult(
        String objectKey,
        String method,
        String url,
        Instant expiresAt,
        Map<String, String> requiredHeaders) {
}
