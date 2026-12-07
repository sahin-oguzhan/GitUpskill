package com.gitupskill.events;

import com.gitupskill.domain.CharacterRank;

import java.time.Instant;

public record UserLeveledUpEvent(
        String eventId,
        String schemaVersion,
        String canonicalUsername,
        String githubUsername,
        int previousLevel,
        int newLevel,
        CharacterRank previousRank,
        CharacterRank newRank,
        int totalXp,
        Instant occurredAt) {
}
