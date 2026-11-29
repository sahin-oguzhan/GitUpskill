package com.techtree.scanner;

public record ArtifactFile(
        String repositoryName,
        String filePath,
        String content) {
}
