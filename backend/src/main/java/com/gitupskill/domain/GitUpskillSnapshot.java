package com.gitupskill.domain;

import java.time.Instant;
import java.util.List;

public record GitUpskillSnapshot(
        String snapshotId,
        String githubUsername,
        String canonicalUsername,
        Instant scannedAt,
        int totalXp,
        int level,
        int currentLevelFloorXp,
        int nextLevelXp,
        int progressPercent,
        CharacterRank characterRank,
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

    public GitUpskillSnapshot(
            String snapshotId,
            String githubUsername,
            String canonicalUsername,
            Instant scannedAt,
            int totalXp,
            int level,
            int currentLevelFloorXp,
            int nextLevelXp,
            int progressPercent,
            CharacterRank characterRank,
            int unlockedNodesCount,
            int totalNodesCount,
            List<String> scannedRepositories,
            List<EvaluatedSkillNode> nodes,
            List<SkillEdge> edges,
            List<BossQuest> bossQuests) {
        this(snapshotId, githubUsername, canonicalUsername, scannedAt, totalXp, level,
                currentLevelFloorXp, nextLevelXp, progressPercent, characterRank,
                unlockedNodesCount, totalNodesCount, scannedRepositories, nodes, edges, bossQuests,
                0, 0, 0, 0, 0,
                scannedRepositories != null ? scannedRepositories.size() : 0, 0L, 0);
    }
}
