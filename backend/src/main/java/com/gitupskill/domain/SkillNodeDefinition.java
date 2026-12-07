package com.gitupskill.domain;

import java.util.List;

public record SkillNodeDefinition(
        String id,
        String name,
        SkillCategory category,
        int tier,
        int baseXp,
        int maxXp,
        List<String> prerequisites,
        String summary) {
}
