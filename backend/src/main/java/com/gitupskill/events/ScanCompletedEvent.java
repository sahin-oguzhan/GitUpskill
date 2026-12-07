package com.gitupskill.events;

import com.gitupskill.domain.CharacterRank;

import java.time.Instant;

public record ScanCompletedEvent(
        String eventId,
        String schemaVersion,
        String snapshotId,
        String canonicalUsername,
        String githubUsername,
        int totalXp,
        int level,
        Integer previousLevel,
        CharacterRank characterRank,
        CharacterRank previousRank,
        int unlockedNodesCount,
        int scannedReposCount,
        Instant occurredAt) {
}
