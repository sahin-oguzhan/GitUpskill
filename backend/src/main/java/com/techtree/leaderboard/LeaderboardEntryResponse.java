package com.techtree.leaderboard;

import com.techtree.domain.CharacterRank;
import com.techtree.persistence.LeaderboardEntry;
import com.techtree.scan.api.TechTreeSnapshotResponse;

import java.time.Instant;

public record LeaderboardEntryResponse(
        long rankPosition,
        String githubUsername,
        String canonicalUsername,
        int totalXp,
        int level,
        TechTreeSnapshotResponse.RankView characterRank,
        int unlockedNodesCount,
        int totalNodesCount,
        int scannedReposCount,
        Instant lastScannedAt) {

    public static LeaderboardEntryResponse fromDomain(LeaderboardEntry entry) {
        CharacterRank rank = entry.characterRank();
        return new LeaderboardEntryResponse(
                entry.rankPosition(),
                entry.githubUsername(),
                entry.canonicalUsername(),
                entry.totalXp(),
                entry.level(),
                new TechTreeSnapshotResponse.RankView(
                        rank.name(),
                        rank.displayTitleTr(),
                        rank.displayTitleEn(),
                        rank.minLevel()),
                entry.unlockedNodesCount(),
                entry.totalNodesCount(),
                entry.scannedReposCount(),
                entry.lastScannedAt());
    }
}
