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
 * Parses GitLab CI (.gitlab-ci.yml) pipelines for CI/CD, automated tests, Docker builds, and Terraform/OpenTofu.
 */
@Component
public class GitLabCiParser implements ArtifactParser {

    private static final Pattern TEST_CMD = Pattern.compile(
            "(mvn\\s+.*test|mvnw\\s+.*test|gradle\\s+.*test|npm\\s+(run\\s+)?test|pnpm\\s+test|pytest|go\\s+test|dotnet\\s+test|cargo\\s+test|vitest|playwright)",
            Pattern.CASE_INSENSITIVE);

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.GITLAB_CI;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        return lower.equals(".gitlab-ci.yml") || lower.endsWith("/.gitlab-ci.yml");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        String content = file.content();
        String lower = content.toLowerCase(Locale.ROOT);
        if (!lower.contains("stages:") && !lower.contains("script:")) {
            return List.of();
        }

        List<DetectedSkillSignal> signals = new ArrayList<>();

        int ciBonus = 0;
        if (lower.contains("stages:")) {
            ciBonus += 30;
        }
        if (lower.contains("cache:")) {
            ciBonus += 25;
        }
        if (lower.contains("rules:") || lower.contains("artifacts:")) {
            ciBonus += 35;
        }
        signals.add(signal("github-actions", file, 220, ciBonus, "GitLab CI/CD automated pipeline"));

        if (TEST_CMD.matcher(content).find()) {
            signals.add(signal("automated-testing", file, 210, 50, "Automated test gate in GitLab CI"));
        }

        if (lower.contains("docker build") || lower.contains("kaniko")) {
            signals.add(signal("docker", file, 190, 40, "Container image build in GitLab CI"));
        }

        if (lower.contains("terraform plan") || lower.contains("terraform validate") || lower.contains("tofu plan")) {
            signals.add(signal("terraform", file, 210, 40, "Terraform / OpenTofu validation in GitLab CI"));
        }

        return signals;
    }

    private DetectedSkillSignal signal(String skillId, ArtifactFile file, int base, int bonus, String summary) {
        return new DetectedSkillSignal(
                skillId, file.repositoryName(), file.filePath(), ArtifactType.GITLAB_CI, base, bonus, summary);
    }
}
