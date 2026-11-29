package com.techtree.scan.api;

import com.techtree.domain.BossQuest;
import com.techtree.domain.CharacterRank;
import com.techtree.domain.EvaluatedSkillNode;
import com.techtree.domain.SkillEdge;
import com.techtree.domain.TechTreeSnapshot;

import java.time.Instant;
import java.util.List;

public record TechTreeSnapshotResponse(
        String snapshotId,
        String githubUsername,
        String canonicalUsername,
        Instant scannedAt,
        int totalXp,
        int level,
        int currentLevelFloorXp,
        int nextLevelXp,
        int progressPercent,
        RankView characterRank,
        int unlockedNodesCount,
        int totalNodesCount,
        List<String> scannedRepositories,
        List<EvaluatedSkillNode> nodes,
        List<SkillEdge> edges,
        List<BossQuest> bossQuests) {

    public static TechTreeSnapshotResponse fromDomain(TechTreeSnapshot snapshot) {
        CharacterRank rank = snapshot.characterRank();
        return new TechTreeSnapshotResponse(
                snapshot.snapshotId(),
                snapshot.githubUsername(),
                snapshot.canonicalUsername(),
                snapshot.scannedAt(),
                snapshot.totalXp(),
                snapshot.level(),
                snapshot.currentLevelFloorXp(),
                snapshot.nextLevelXp(),
                snapshot.progressPercent(),
                new RankView(rank.name(), rank.displayTitleTr(), rank.displayTitleEn(), rank.minLevel()),
                snapshot.unlockedNodesCount(),
                snapshot.totalNodesCount(),
                snapshot.scannedRepositories(),
                snapshot.nodes(),
                snapshot.edges(),
                snapshot.bossQuests());
    }

    public record RankView(String code, String titleTr, String titleEn, int minLevel) {
    }
}
