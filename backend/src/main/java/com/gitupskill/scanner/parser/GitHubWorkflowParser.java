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
 * Parses .github/workflows/*.yml files for CI/CD, automated tests, container publishing, and IaC automation.
 */
@Component
public class GitHubWorkflowParser implements ArtifactParser {

    private static final Pattern JOBS_BLOCK = Pattern.compile("(?m)^\\s*jobs\\s*:");
    private static final Pattern TEST_STEP = Pattern.compile(
            "(mvn\\s+.*test|mvnw\\s+.*test|npm\\s+(run\\s+)?test|pnpm\\s+test|pytest|go\\s+test|dotnet\\s+test|cargo\\s+test|vitest|playwright|gradle\\s+.*test)",
            Pattern.CASE_INSENSITIVE);

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.GITHUB_WORKFLOW;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        return lower.startsWith(".github/workflows/")
                && (lower.endsWith(".yml") || lower.endsWith(".yaml"));
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        String content = file.content();
        if (!JOBS_BLOCK.matcher(content).find()) {
            return List.of();
        }

        String lower = content.toLowerCase(Locale.ROOT);
        List<DetectedSkillSignal> signals = new ArrayList<>();

        int ciBonus = 0;
        List<String> features = new ArrayList<>();
        if (lower.contains("strategy:") && lower.contains("matrix:")) {
            ciBonus += 45;
            features.add("matrix builds");
        }
        if (lower.contains("permissions:")) {
            ciBonus += 35;
            features.add("scoped GITHUB_TOKEN permissions");
        }
        if (lower.contains("cache")) {
            ciBonus += 20;
            features.add("dependency caching");
        }

        String ciSummary = features.isEmpty()
                ? "GitHub Actions CI/CD workflow"
                : "GitHub Actions CI/CD (" + String.join(", ", features) + ")";
        signals.add(new DetectedSkillSignal(
                "github-actions", file.repositoryName(), file.filePath(), ArtifactType.GITHUB_WORKFLOW, 220, ciBonus, ciSummary));

        if (TEST_STEP.matcher(content).find()) {
            signals.add(new DetectedSkillSignal(
                    "automated-testing",
                    file.repositoryName(),
                    file.filePath(),
                    ArtifactType.GITHUB_WORKFLOW,
                    200,
                    50,
                    "Automated CI test execution gate in GitHub Actions"));
        }

        if (lower.contains("docker/build-push-action") || lower.contains("docker build")) {
            signals.add(new DetectedSkillSignal(
                    "docker",
                    file.repositoryName(),
                    file.filePath(),
                    ArtifactType.GITHUB_WORKFLOW,
                    180,
                    40,
                    "Automated Docker container image pipeline"));
        }

        if (lower.contains("hashicorp/setup-terraform") || lower.contains("terraform plan") || lower.contains("terraform validate")) {
            signals.add(new DetectedSkillSignal(
                    "terraform",
                    file.repositoryName(),
                    file.filePath(),
                    ArtifactType.GITHUB_WORKFLOW,
                    200,
                    40,
                    "Automated Terraform validation/plan CI workflow"));
        }

        return signals;
    }
}
