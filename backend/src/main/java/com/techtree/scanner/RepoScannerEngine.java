package com.techtree.scanner;

import com.techtree.common.validation.GitHubUsername;
import com.techtree.domain.ArtifactType;
import com.techtree.domain.DetectedSkillSignal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Coordinates repository discovery, repo quality/depth evaluation (fork penalty, test files,
 * README, Compose, strict TypeScript, recency, community stars), manifest filtering,
 * bounded download, and execution of all registered ArtifactParsers.
 */
@Service
public class RepoScannerEngine {

    static final double FORK_MULTIPLIER = 0.25;
    static final double MAX_ORIGINAL_MULTIPLIER = 1.45;

    private static final Pattern TEST_FILE_PATTERN = Pattern.compile(
            "(^|/)("
                    + ".*(test|tests|spec)\\.(java|kt|cs|ts|tsx|js|jsx)"
                    + "|.*_test\\.(go|py|rs|dart)"
                    + "|test_.*\\.py"
                    + ")$",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern STRICT_TSCONFIG_PATTERN = Pattern.compile(
            "\"strict\"\\s*:\\s*true",
            Pattern.CASE_INSENSITIVE);

    private final GitHubRepoClient repoClient;
    private final List<ArtifactParser> parsers;
    private final ScannerProperties properties;
    private final Clock clock;

    @Autowired
    public RepoScannerEngine(
            GitHubRepoClient repoClient,
            List<ArtifactParser> parsers,
            ScannerProperties properties) {
        this(repoClient, parsers, properties, Clock.systemUTC());
    }

    RepoScannerEngine(
            GitHubRepoClient repoClient,
            List<ArtifactParser> parsers,
            ScannerProperties properties,
            Clock clock) {
        this.repoClient = repoClient;
        this.parsers = List.copyOf(parsers);
        this.properties = properties;
        this.clock = clock;
    }

    public RepoScanOutput scanUserRepositories(GitHubUsername username, String optionalGitHubToken) {
        List<GitHubRepoClient.GitHubRepoSummary> repos = repoClient.listPublicRepositories(
                username, optionalGitHubToken, properties.getMaxReposPerScan());

        List<String> scannedRepoNames = new ArrayList<>();
        List<DetectedSkillSignal> allSignals = new ArrayList<>();

        for (GitHubRepoClient.GitHubRepoSummary repo : repos) {
            scannedRepoNames.add(repo.name());
            List<GitHubRepoClient.RepoTreeEntry> entries = repoClient.listRepositoryFiles(
                    username, repo.name(), repo.defaultBranch(), optionalGitHubToken);

            RepoTreeSignals treeSignals = inspectTreeEngineeringSignals(entries);
            boolean strictTsConfig = false;
            if (!repo.fork() && treeSignals.tsconfigPath() != null) {
                Optional<String> tsContent = repoClient.fetchFileContent(
                        username, repo.name(), treeSignals.tsconfigPath(),
                        optionalGitHubToken, properties.getMaxFileBytes());
                if (tsContent.isPresent() && STRICT_TSCONFIG_PATTERN.matcher(tsContent.get()).find()) {
                    strictTsConfig = true;
                }
            }

            double qualityMultiplier = computeRepoQualityMultiplier(repo, treeSignals, strictTsConfig);
            String qualityBadge = buildQualityTag(repo, treeSignals, strictTsConfig);

            List<DetectedSkillSignal> repoSignals = new ArrayList<>();
            int parsedInRepo = 0;
            for (GitHubRepoClient.RepoTreeEntry entry : entries) {
                if (parsedInRepo >= properties.getMaxFilesPerRepo()) {
                    break;
                }
                if (entry.sizeBytes() > properties.getMaxFileBytes()) {
                    continue;
                }

                List<ArtifactParser> matchingParsers = findMatchingParsers(entry.path());
                if (matchingParsers.isEmpty()) {
                    continue;
                }

                Optional<String> maybeContent = repoClient.fetchFileContent(
                        username, repo.name(), entry.path(), optionalGitHubToken, properties.getMaxFileBytes());
                if (maybeContent.isEmpty()) {
                    continue;
                }

                parsedInRepo++;
                ArtifactFile file = new ArtifactFile(repo.name(), entry.path(), maybeContent.get());
                for (ArtifactParser parser : matchingParsers) {
                    repoSignals.addAll(parser.parse(file));
                }
            }

            // Emit real code-tree depth signals when authentic test files or Compose stacks exist
            if (treeSignals.testFileCount() > 0) {
                int testBonus = treeSignals.testFileCount() >= 4 ? 75 : 35;
                repoSignals.add(new DetectedSkillSignal(
                        "automated-testing",
                        repo.name(),
                        treeSignals.sampleTestPath(),
                        ArtifactType.REPO_METADATA,
                        210,
                        testBonus,
                        treeSignals.testFileCount() + " verified test files in repository tree"));
            }
            if (treeSignals.composePath() != null) {
                repoSignals.add(new DetectedSkillSignal(
                        "docker",
                        repo.name(),
                        treeSignals.composePath(),
                        ArtifactType.REPO_METADATA,
                        200,
                        45,
                        "Docker Compose multi-service stack"));
            }

            for (DetectedSkillSignal raw : repoSignals) {
                allSignals.add(applyQualityMultiplier(raw, qualityMultiplier, qualityBadge));
            }
        }

        return new RepoScanOutput(List.copyOf(scannedRepoNames), List.copyOf(allSignals));
    }

    public List<DetectedSkillSignal> parseLocalArtifacts(List<ArtifactFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        List<DetectedSkillSignal> signals = new ArrayList<>();
        for (ArtifactFile file : files) {
            for (ArtifactParser parser : findMatchingParsers(file.filePath())) {
                signals.addAll(parser.parse(file));
            }
        }
        return List.copyOf(signals);
    }

    double computeRepoQualityMultiplier(
            GitHubRepoClient.GitHubRepoSummary repo,
            RepoTreeSignals tree,
            boolean strictTsConfig) {
        if (repo.fork()) {
            return FORK_MULTIPLIER;
        }

        double multiplier = 1.0;

        if (tree.testFileCount() >= 4) {
            multiplier += 0.20;
        } else if (tree.testFileCount() >= 1) {
            multiplier += 0.12;
        }

        if (tree.hasSubstantialReadme()) {
            multiplier += 0.05;
        }
        if (tree.composePath() != null) {
            multiplier += 0.05;
        }
        if (strictTsConfig) {
            multiplier += 0.06;
        }

        if (repo.pushedAt() != null) {
            long daysAgo = Duration.between(repo.pushedAt(), Instant.now(clock)).toDays();
            if (daysAgo <= 180) {
                multiplier += 0.08;
            } else if (daysAgo <= 365) {
                multiplier += 0.04;
            }
        }

        if (repo.stargazersCount() >= 50) {
            multiplier += 0.10;
        } else if (repo.stargazersCount() >= 10) {
            multiplier += 0.05;
        }

        return Math.min(MAX_ORIGINAL_MULTIPLIER, multiplier);
    }

    private RepoTreeSignals inspectTreeEngineeringSignals(List<GitHubRepoClient.RepoTreeEntry> entries) {
        int testFileCount = 0;
        String sampleTestPath = null;
        boolean hasSubstantialReadme = false;
        String composePath = null;
        String tsconfigPath = null;

        for (GitHubRepoClient.RepoTreeEntry entry : entries) {
            if (entry.path() == null) {
                continue;
            }
            String normalized = entry.path().replace('\\', '/');
            String lower = normalized.toLowerCase(Locale.ROOT);
            if (lower.contains("node_modules/") || lower.contains("vendor/") || lower.contains("dist/")) {
                continue;
            }

            if (TEST_FILE_PATTERN.matcher(normalized).find()) {
                testFileCount++;
                if (sampleTestPath == null) {
                    sampleTestPath = normalized;
                }
            }

            String fileName = lower.contains("/") ? lower.substring(lower.lastIndexOf('/') + 1) : lower;
            if ((fileName.equals("readme.md") || fileName.equals("readme.rst")) && entry.sizeBytes() >= 400) {
                hasSubstantialReadme = true;
            }
            if (composePath == null && (fileName.equals("docker-compose.yml")
                    || fileName.equals("docker-compose.yaml")
                    || fileName.equals("compose.yml")
                    || fileName.equals("compose.yaml"))) {
                composePath = normalized;
            }
            if (tsconfigPath == null && fileName.equals("tsconfig.json") && entry.sizeBytes() <= properties.getMaxFileBytes()) {
                tsconfigPath = normalized;
            }
        }

        return new RepoTreeSignals(testFileCount, sampleTestPath, hasSubstantialReadme, composePath, tsconfigPath);
    }

    private DetectedSkillSignal applyQualityMultiplier(
            DetectedSkillSignal raw,
            double multiplier,
            String qualityTag) {
        int scaledBase = Math.max(1, (int) Math.round(raw.basePoints() * multiplier));
        int scaledBonus = (int) Math.round(raw.bonusPoints() * multiplier);
        String summary = (qualityTag == null || qualityTag.isBlank())
                ? raw.evidenceSummary()
                : raw.evidenceSummary() + " [" + qualityTag + "]";
        return new DetectedSkillSignal(
                raw.skillId(),
                raw.repositoryName(),
                raw.filePath(),
                raw.artifactType(),
                scaledBase,
                scaledBonus,
                summary);
    }

    private String buildQualityTag(
            GitHubRepoClient.GitHubRepoSummary repo,
            RepoTreeSignals tree,
            boolean strictTsConfig) {
        if (repo.fork()) {
            return "fork 0.25x";
        }
        List<String> tags = new ArrayList<>();
        if (tree.testFileCount() > 0) {
            tags.add(tree.testFileCount() + " tests");
        }
        if (strictTsConfig) {
            tags.add("strict TS");
        }
        if (tree.hasSubstantialReadme()) {
            tags.add("docs");
        }
        return tags.isEmpty() ? "" : String.join(", ", tags);
    }

    private List<ArtifactParser> findMatchingParsers(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return List.of();
        }
        String normalized = filePath.replace('\\', '/');
        List<ArtifactParser> matches = new ArrayList<>();
        for (ArtifactParser parser : parsers) {
            if (parser.supportsPath(normalized)) {
                matches.add(parser);
            }
        }
        return matches;
    }

    record RepoTreeSignals(
            int testFileCount,
            String sampleTestPath,
            boolean hasSubstantialReadme,
            String composePath,
            String tsconfigPath) {
    }

    public record RepoScanOutput(
            List<String> scannedRepositories,
            List<DetectedSkillSignal> signals) {
    }
}
