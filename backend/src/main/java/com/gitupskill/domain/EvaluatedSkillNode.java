package com.gitupskill.domain;

import java.util.List;

public record EvaluatedSkillNode(
        String id,
        String name,
        SkillCategory category,
        int tier,
        NodeStatus status,
        int xp,
        int maxXp,
        int masteryLevel,
        List<String> prerequisites,
        String summary,
        List<SkillEvidence> evidences) {
}
