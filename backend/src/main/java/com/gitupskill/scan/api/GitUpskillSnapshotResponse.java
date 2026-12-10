package com.gitupskill.scan.api;

import com.gitupskill.domain.BossQuest;
import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.EvaluatedSkillNode;
import com.gitupskill.domain.SkillEdge;
import com.gitupskill.domain.GitUpskillSnapshot;

import java.time.Instant;
import java.util.List;

public record GitUpskillSnapshotResponse(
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
        List<BossQuest> bossQuests,
        int breadthScore,
        int depthScore,
        int breadthXp,
        int depthXp,
        int impactXp,
        int publicReposCount,
        long totalStars,
        int accountAgeYears) {

    public static GitUpskillSnapshotResponse fromDomain(GitUpskillSnapshot snapshot) {
        CharacterRank rank = snapshot.characterRank();
        return new GitUpskillSnapshotResponse(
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
                snapshot.bossQuests(),
                snapshot.breadthScore(),
                snapshot.depthScore(),
                snapshot.breadthXp(),
                snapshot.depthXp(),
                snapshot.impactXp(),
                snapshot.publicReposCount(),
                snapshot.totalStars(),
                snapshot.accountAgeYears());
    }

    public record RankView(String code, String titleTr, String titleEn, int minLevel) {
    }
}
