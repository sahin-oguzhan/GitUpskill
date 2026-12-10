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
        Instant lastScannedAt,
        int breadthScore,
        int depthScore,
        int publicReposCount,
        long totalStars) {

    public LeaderboardEntry(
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
        this(rankPosition, githubUsername, canonicalUsername, totalXp, level, characterRank,
                unlockedNodesCount, totalNodesCount, scannedReposCount, lastScannedAt,
                0, 0, scannedReposCount, 0L);
    }
}
