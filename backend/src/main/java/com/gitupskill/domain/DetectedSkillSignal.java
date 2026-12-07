package com.gitupskill.domain;

public record DetectedSkillSignal(
        String skillId,
        String repositoryName,
        String filePath,
        ArtifactType artifactType,
        int basePoints,
        int bonusPoints,
        String evidenceSummary) {

    public int totalPoints() {
        return Math.max(0, basePoints) + Math.max(0, bonusPoints);
    }
}
