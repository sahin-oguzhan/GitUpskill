package com.gitupskill.events;

import java.time.Instant;

public record ActivityEntry(
        String eventId,
        String eventType,
        String canonicalUsername,
        String summary,
        Instant occurredAt) {
}
