package com.gitupskill.scanner;

public record ArtifactFile(
        String repositoryName,
        String filePath,
        String content) {
}
