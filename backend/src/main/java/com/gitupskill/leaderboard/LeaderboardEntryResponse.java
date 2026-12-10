package com.gitupskill.leaderboard;

import com.gitupskill.domain.CharacterRank;
import com.gitupskill.persistence.LeaderboardEntry;
import com.gitupskill.scan.api.GitUpskillSnapshotResponse;

import java.time.Instant;

public record LeaderboardEntryResponse(
        long rankPosition,
        String githubUsername,
        String canonicalUsername,
        int totalXp,
        int level,
        GitUpskillSnapshotResponse.RankView characterRank,
        int unlockedNodesCount,
        int totalNodesCount,
        int scannedReposCount,
        Instant lastScannedAt,
        int breadthScore,
        int depthScore,
        int publicReposCount,
        long totalStars) {

    public static LeaderboardEntryResponse fromDomain(LeaderboardEntry entry) {
        CharacterRank rank = entry.characterRank();
        return new LeaderboardEntryResponse(
                entry.rankPosition(),
                entry.githubUsername(),
                entry.canonicalUsername(),
                entry.totalXp(),
                entry.level(),
                new GitUpskillSnapshotResponse.RankView(
                        rank.name(),
                        rank.displayTitleTr(),
                        rank.displayTitleEn(),
                        rank.minLevel()),
                entry.unlockedNodesCount(),
                entry.totalNodesCount(),
                entry.scannedReposCount(),
                entry.lastScannedAt(),
                entry.breadthScore(),
                entry.depthScore(),
                entry.publicReposCount(),
                entry.totalStars());
    }
}
