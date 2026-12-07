package com.gitupskill.scanner;

import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.DetectedSkillSignal;

import java.util.List;

public interface ArtifactParser {

    ArtifactType artifactType();

    boolean supportsPath(String normalizedPath);

    List<DetectedSkillSignal> parse(ArtifactFile file);
}
