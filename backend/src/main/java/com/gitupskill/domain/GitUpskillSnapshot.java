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
        List<BossQuest> bossQuests) {
}
