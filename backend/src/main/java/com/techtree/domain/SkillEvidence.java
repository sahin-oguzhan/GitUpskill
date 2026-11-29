package com.techtree.domain;

public record SkillEvidence(
        String repositoryName,
        String filePath,
        ArtifactType artifactType,
        int xpAwarded,
        String summary) {
}
