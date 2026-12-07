package com.gitupskill.persistence;

import com.gitupskill.domain.CharacterRank;

import java.time.Instant;

/**
 * Ranked developer summary projected for the GitUpskill global and filtered leaderboards.
 */
public record LeaderboardEntry(
        long rankPosition,
        String githubUsername,
        String canonicalUsername,
        int totalXp,
        int level,
        CharacterRank characterRank,
        int unlockedNodesCount,
        int totalNodesCount,
        int scannedReposCount,
        Instant lastScannedAt) {
}
