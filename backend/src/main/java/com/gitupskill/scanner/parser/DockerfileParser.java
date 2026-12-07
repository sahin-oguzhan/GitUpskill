package com.gitupskill.scanner.parser;

import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.DetectedSkillSignal;
import com.gitupskill.scanner.ArtifactFile;
import com.gitupskill.scanner.ArtifactParser;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Parses Dockerfiles and rewards production container hardening (multi-stage, non-root USER, HEALTHCHECK).
 */
@Component
public class DockerfileParser implements ArtifactParser {

    private static final Pattern FROM_LINE = Pattern.compile("^\\s*FROM\\s+(.+)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern NON_ROOT_USER = Pattern.compile("^\\s*USER\\s+(?!root\\b|0\\b)\\S+", Pattern.CASE_INSENSITIVE);
    private static final Pattern HEALTHCHECK_LINE = Pattern.compile("^\\s*HEALTHCHECK\\s+", Pattern.CASE_INSENSITIVE);

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.DOCKERFILE;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String fileName = normalizedPath.contains("/")
                ? normalizedPath.substring(normalizedPath.lastIndexOf('/') + 1)
                : normalizedPath;
        String lower = fileName.toLowerCase(Locale.ROOT);
        return lower.equals("dockerfile")
                || lower.startsWith("dockerfile.")
                || lower.endsWith(".dockerfile");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        int fromCount = 0;
        boolean multiStageNamed = false;
        boolean nonRootUser = false;
        boolean healthcheck = false;
        boolean minimalBase = false;

        for (String line : file.content().split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            var fromMatcher = FROM_LINE.matcher(trimmed);
            if (fromMatcher.matches()) {
                fromCount++;
                String spec = fromMatcher.group(1).toLowerCase(Locale.ROOT);
                if (spec.contains(" as ")) {
                    multiStageNamed = true;
                }
                if (spec.contains("alpine") || spec.contains("distroless") || spec.contains("slim")) {
                    minimalBase = true;
                }
            }
            if (NON_ROOT_USER.matcher(trimmed).find()) {
                nonRootUser = true;
            }
            if (HEALTHCHECK_LINE.matcher(trimmed).find()) {
                healthcheck = true;
            }
        }

        if (fromCount == 0) {
            return List.of();
        }

        int bonus = 0;
        List<String> highlights = new ArrayList<>();
        if (fromCount >= 2 || multiStageNamed) {
            bonus += 55;
            highlights.add("multi-stage build");
        }
        if (nonRootUser) {
            bonus += 45;
            highlights.add("non-root USER");
        }
        if (healthcheck) {
            bonus += 25;
            highlights.add("HEALTHCHECK");
        }
        if (minimalBase) {
            bonus += 20;
            highlights.add("slim/alpine base");
        }

        String summary = highlights.isEmpty()
                ? "Containerized Dockerfile"
                : "Hardened Dockerfile (" + String.join(", ", highlights) + ")";

        return List.of(new DetectedSkillSignal(
                "docker", file.repositoryName(), file.filePath(), ArtifactType.DOCKERFILE, 220, bonus, summary));
    }
}
