package com.gitupskill.domain;

import java.util.List;

public record BossQuest(
        String questId,
        String targetSkillId,
        String targetSkillName,
        String bossTitle,
        Difficulty difficulty,
        int xpReward,
        String brief,
        String deliverableArtifact,
        List<String> acceptanceCriteria,
        boolean prerequisitesMet) {

    public enum Difficulty {
        NORMAL,
        EPIC,
        LEGENDARY
    }
}
