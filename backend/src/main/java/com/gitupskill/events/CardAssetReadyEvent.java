package com.gitupskill.events;

import java.time.Instant;

public record CardAssetReadyEvent(
        String eventId,
        String schemaVersion,
        String canonicalUsername,
        String snapshotId,
        String objectKey,
        String contentType,
        long sizeBytes,
        Instant occurredAt) {
}
