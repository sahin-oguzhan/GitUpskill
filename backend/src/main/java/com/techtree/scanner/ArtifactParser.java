package com.techtree.scanner;

import com.techtree.domain.ArtifactType;
import com.techtree.domain.DetectedSkillSignal;

import java.util.List;

public interface ArtifactParser {

    ArtifactType artifactType();

    boolean supportsPath(String normalizedPath);

    List<DetectedSkillSignal> parse(ArtifactFile file);
}
