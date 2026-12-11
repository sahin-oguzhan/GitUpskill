package com.gitupskill.scanner;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.DetectedSkillSignal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Coordinates repository discovery, anti-gaming real code/infra verification,
 * ecosystem manifest-to-source coupling, repo quality/depth evaluation
 * (fork penalty, real >=150B test files, README, Compose, strict TypeScript, recency, stars),
 * bounded download, and execution of all registered ArtifactParsers.
 */
@Service
public class RepoScannerEngine {

    static final double FORK_MULTIPLIER = 0.25;
    static final double TOY_REPO_MULTIPLIER = 0.45;
    static final double MAX_ORIGINAL_MULTIPLIER = 3.00;
    static final int HIGH_IMPACT_STAR_THRESHOLD = 25;

    static final int MIN_MEANINGFUL_FILE_BYTES = 51;
    static final int MIN_ENGINEERING_FILES = 2;
    static final long MIN_ENGINEERING_BYTES = 800L;
    static final int MATURE_MIN_ENGINEERING_FILES = 4;
    static final long MATURE_MIN_ENGINEERING_BYTES = 3000L;
    static final int MIN_TEST_FILE_BYTES = 150;

    private static final List<String> IGNORED_SEGMENTS = List.of(
            "node_modules/", "dist/", "build/", "target/", "vendor/",
            ".terraform/", ".git/", ".next/", "out/");

    private static final Set<String> SOURCE_EXTENSIONS = Set.of(
            ".java", ".kt", ".ts", ".tsx", ".js", ".jsx", ".mjs", ".cjs",
            ".vue", ".svelte", ".py", ".go", ".cs", ".rs", ".dart", ".swift", ".sql");

    private static final Pattern TEST_FILE_PATTERN = Pattern.compile(
            "(^|/)("
                    + ".*(test|tests|spec)\\.(java|kt|cs|ts|tsx|js|jsx|swift)"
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
        boolean hasToken = (optionalGitHubToken != null && !optionalGitHubToken.isBlank())
                || (properties.getServerFallbackToken() != null && !properties.getServerFallbackToken().isBlank());
        int repoLimit = hasToken ? properties.getMaxReposPerScanWithToken() : properties.getMaxReposPerScan();
        GitHubRepoClient.ScanSeed scanSeed = repoClient.fetchScanSeed(
                username, optionalGitHubToken, repoLimit);
        GitHubRepoClient.GitHubAccountMetrics accountMetrics;
        List<GitHubRepoClient.GitHubRepoSummary> repos;
        if (scanSeed != null) {
            accountMetrics = scanSeed.accountMetrics();
            repos = scanSeed.repositories();
        } else {
            // Compatibility for mocked GitHubRepoClient instances that stub legacy methods directly
            accountMetrics = repoClient.fetchAccountMetrics(username, optionalGitHubToken);
            repos = repoClient.listPublicRepositories(username, optionalGitHubToken, repoLimit);
        }

        List<String> scannedRepoNames = new ArrayList<>();
        List<DetectedSkillSignal> allSignals = new ArrayList<>();

        for (GitHubRepoClient.GitHubRepoSummary repo : repos) {
            scannedRepoNames.add(repo.name());
            List<GitHubRepoClient.RepoTreeEntry> entries = repoClient.listRepositoryFiles(
                    username, repo.name(), repo.defaultBranch(), optionalGitHubToken);

            RepoTreeSignals treeSignals = inspectTreeEngineeringSignals(entries);

            // Anti-gaming shell/empty repo gate: require >= 2 meaningful engineering files (>50B)
            // and >= 800 total bytes of real source code or DevOps/IaC configuration,
            // unless it is a genuinely starred original project (>= 25 stars) with real code/docs.
            boolean passesGate = treeSignals.passesEngineeringGate()
                    || (!repo.fork() && repo.stargazersCount() >= HIGH_IMPACT_STAR_THRESHOLD
                    && (treeSignals.engineeringFileCount() >= 1 || treeSignals.hasSubstantialReadme()));
            if (!passesGate) {
                continue;
            }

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

                List<ArtifactParser> eligibleParsers = findMatchingParsers(entry.path()).stream()
                        .filter(p -> hasMatchingSourceForParser(p.artifactType(), treeSignals))
                        .toList();
                if (eligibleParsers.isEmpty()) {
                    continue;
                }

                Optional<String> maybeContent = repoClient.fetchFileContent(
                        username, repo.name(), entry.path(), optionalGitHubToken, properties.getMaxFileBytes());
                if (maybeContent.isEmpty()) {
                    continue;
                }

                parsedInRepo++;
                ArtifactFile file = new ArtifactFile(repo.name(), entry.path(), maybeContent.get());
                for (ArtifactParser parser : eligibleParsers) {
                    repoSignals.addAll(parser.parse(file));
                }
            }

            // Emit real code-tree depth signals when authentic (>=150B) test files, Compose stacks, or JS/TS source exist
            if (treeSignals.sourceEcosystems().contains(SourceEcosystem.JS_TS)) {
                boolean hasTsSignal = repoSignals.stream().anyMatch(s -> s.skillId().equals("typescript"));
                if (!hasTsSignal) {
                    int jsTreeBonus = strictTsConfig ? 55 : 0;
                    repoSignals.add(new DetectedSkillSignal(
                            "typescript",
                            repo.name(),
                            treeSignals.tsconfigPath() != null ? treeSignals.tsconfigPath() : "src",
                            ArtifactType.REPO_METADATA,
                            180,
                            jsTreeBonus,
                            strictTsConfig ? "Strict TypeScript source tree" : "Modern JavaScript source files in repository"));
                } else if (strictTsConfig) {
                    // Reward strict tsconfig.json with an explicit Type-Safety bonus on top of package.json
                    repoSignals.replaceAll(sig -> sig.skillId().equals("typescript")
                            ? new DetectedSkillSignal(
                                    sig.skillId(),
                                    sig.repositoryName(),
                                    sig.filePath(),
                                    sig.artifactType(),
                                    sig.basePoints(),
                                    sig.bonusPoints() + 35,
                                    sig.evidenceSummary() + " + strict tsconfig")
                            : sig);
                }
            }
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
            if (treeSignals.sourceEcosystems().contains(SourceEcosystem.SWIFT)) {
                boolean hasMobileSignal = repoSignals.stream().anyMatch(s -> s.skillId().equals("mobile-cross"));
                if (!hasMobileSignal) {
                    repoSignals.add(new DetectedSkillSignal(
                            "mobile-cross",
                            repo.name(),
                            "Package.swift",
                            ArtifactType.REPO_METADATA,
                            230,
                            treeSignals.testFileCount() > 0 ? 45 : 15,
                            "Swift / Apple ecosystem application"));
                }
            }

            for (DetectedSkillSignal raw : repoSignals) {
                allSignals.add(applyQualityMultiplier(raw, qualityMultiplier, qualityBadge));
            }
        }

        return new RepoScanOutput(List.copyOf(scannedRepoNames), List.copyOf(allSignals), accountMetrics);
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

    private boolean isToyPenalized(GitHubRepoClient.GitHubRepoSummary repo, RepoTreeSignals tree) {
        boolean exemptFromToyPenalty = repo.stargazersCount() >= HIGH_IMPACT_STAR_THRESHOLD
                || (tree.testFileCount() >= 1 && tree.totalEngineeringBytes() >= 1200L);
        return tree.isToySized() && !exemptFromToyPenalty;
    }

    double computeRepoQualityMultiplier(
            GitHubRepoClient.GitHubRepoSummary repo,
            RepoTreeSignals tree,
            boolean strictTsConfig) {
        if (repo.fork()) {
            return FORK_MULTIPLIER;
        }

        // Tiny / toy repos earn reduced 0.45x multiplier, unless they are well-tested utilities
        // or community-validated starred packages (>= 25 stars).
        if (isToyPenalized(repo, tree)) {
            return TOY_REPO_MULTIPLIER;
        }

        double multiplier = 1.0;

        if (tree.testFileCount() >= 4) {
            multiplier += 0.25;
        } else if (tree.testFileCount() >= 1) {
            multiplier += 0.14;
        }

        if (tree.hasSubstantialReadme()) {
            multiplier += 0.06;
        }
        if (tree.composePath() != null) {
            multiplier += 0.05;
        }
        if (strictTsConfig) {
            multiplier += 0.08;
        }

        // Star-independent codebase depth & maturity bonus
        if (tree.engineeringFileCount() >= 15 && tree.totalEngineeringBytes() >= 25_000L) {
            multiplier += 0.18;
        } else if (tree.engineeringFileCount() >= 8 && tree.totalEngineeringBytes() >= 10_000L) {
            multiplier += 0.09;
        }

        if (repo.pushedAt() != null) {
            long daysAgo = Duration.between(repo.pushedAt(), Instant.now(clock)).toDays();
            if (daysAgo <= 180) {
                multiplier += 0.08;
            } else if (daysAgo <= 365) {
                multiplier += 0.04;
            }
        }

        // Logarithmic open-source impact bonus (optional accelerator, never a gate)
        if (repo.stargazersCount() >= 10) {
            multiplier += 0.28 * Math.log10(repo.stargazersCount());
        }

        return Math.min(MAX_ORIGINAL_MULTIPLIER, multiplier);
    }

    private boolean hasMatchingSourceForParser(ArtifactType type, RepoTreeSignals tree) {
        return switch (type) {
            case POM_XML, GRADLE_BUILD -> tree.sourceEcosystems().contains(SourceEcosystem.JVM);
            case PACKAGE_JSON -> tree.sourceEcosystems().contains(SourceEcosystem.JS_TS);
            case PYTHON_MANIFEST -> tree.sourceEcosystems().contains(SourceEcosystem.PYTHON);
            case GO_MOD -> tree.sourceEcosystems().contains(SourceEcosystem.GO);
            case DOTNET_CSPROJ -> tree.sourceEcosystems().contains(SourceEcosystem.DOTNET);
            case RUST_CARGO -> tree.sourceEcosystems().contains(SourceEcosystem.RUST);
            case FLUTTER_PUBSPEC -> tree.sourceEcosystems().contains(SourceEcosystem.DART);
            // Direct infrastructure/CI parsers read real executable config directly -> always exempt
            case DOCKERFILE, KUBERNETES_MANIFEST, TERRAFORM, GITHUB_WORKFLOW, GITLAB_CI, REPO_METADATA -> true;
        };
    }

    private RepoTreeSignals inspectTreeEngineeringSignals(List<GitHubRepoClient.RepoTreeEntry> entries) {
        int testFileCount = 0;
        String sampleTestPath = null;
        boolean hasSubstantialReadme = false;
        String composePath = null;
        String tsconfigPath = null;
        int engineeringFileCount = 0;
        long totalEngineeringBytes = 0L;
        EnumSet<SourceEcosystem> sourceEcosystems = EnumSet.noneOf(SourceEcosystem.class);

        for (GitHubRepoClient.RepoTreeEntry entry : entries) {
            if (entry.path() == null || entry.path().isBlank()) {
                continue;
            }
            String normalized = entry.path().replace('\\', '/');
            String lower = normalized.toLowerCase(Locale.ROOT);
            if (isIgnoredPath(lower)) {
                continue;
            }

            String fileName = lower.contains("/") ? lower.substring(lower.lastIndexOf('/') + 1) : lower;

            // Count meaningful source code & DevOps/IaC engineering files (> 50 bytes)
            if (entry.sizeBytes() >= MIN_MEANINGFUL_FILE_BYTES) {
                SourceEcosystem ecosystem = detectSourceEcosystem(lower);
                boolean isSource = ecosystem != null || lower.endsWith(".sql");
                boolean isInfra = isDevOpsInfraFile(lower, fileName);

                if (ecosystem != null) {
                    sourceEcosystems.add(ecosystem);
                }
                if (isSource || isInfra) {
                    engineeringFileCount++;
                    totalEngineeringBytes += entry.sizeBytes();
                }
            }

            // 0-byte / stub fake test guard: require >= 150 bytes for authentic test files
            if (entry.sizeBytes() >= MIN_TEST_FILE_BYTES && TEST_FILE_PATTERN.matcher(normalized).find()) {
                testFileCount++;
                if (sampleTestPath == null) {
                    sampleTestPath = normalized;
                }
            }

            if ((fileName.equals("readme.md") || fileName.equals("readme.rst")) && entry.sizeBytes() >= 400) {
                hasSubstantialReadme = true;
            }
            if (composePath == null && isComposeFile(fileName)) {
                composePath = normalized;
            }
            if (tsconfigPath == null && fileName.equals("tsconfig.json") && entry.sizeBytes() <= properties.getMaxFileBytes()) {
                tsconfigPath = normalized;
            }
        }

        return new RepoTreeSignals(
                testFileCount,
                sampleTestPath,
                hasSubstantialReadme,
                composePath,
                tsconfigPath,
                engineeringFileCount,
                totalEngineeringBytes,
                Set.copyOf(sourceEcosystems));
    }

    private boolean isIgnoredPath(String lowerPath) {
        for (String seg : IGNORED_SEGMENTS) {
            if (lowerPath.startsWith(seg) || lowerPath.contains("/" + seg)) {
                return true;
            }
        }
        return false;
    }

    private SourceEcosystem detectSourceEcosystem(String lowerPath) {
        String ext = extractExtension(lowerPath);
        if (!SOURCE_EXTENSIONS.contains(ext)) {
            return null;
        }
        return switch (ext) {
            case ".java", ".kt" -> SourceEcosystem.JVM;
            case ".ts", ".tsx", ".js", ".jsx", ".mjs", ".cjs", ".vue", ".svelte" -> SourceEcosystem.JS_TS;
            case ".py" -> SourceEcosystem.PYTHON;
            case ".go" -> SourceEcosystem.GO;
            case ".cs" -> SourceEcosystem.DOTNET;
            case ".rs" -> SourceEcosystem.RUST;
            case ".dart" -> SourceEcosystem.DART;
            case ".swift" -> SourceEcosystem.SWIFT;
            default -> null;
        };
    }

    private boolean isDevOpsInfraFile(String lowerPath, String fileName) {
        if (lowerPath.endsWith(".tf")) {
            return true;
        }
        if (fileName.equals("dockerfile") || fileName.startsWith("dockerfile.") || fileName.endsWith(".dockerfile")) {
            return true;
        }
        if (fileName.equals(".gitlab-ci.yml") || isComposeFile(fileName)) {
            return true;
        }
        if (lowerPath.startsWith(".github/workflows/")
                && (lowerPath.endsWith(".yml") || lowerPath.endsWith(".yaml"))) {
            return true;
        }
        if ((lowerPath.endsWith(".yml") || lowerPath.endsWith(".yaml"))
                && (lowerPath.startsWith("k8s/") || lowerPath.contains("/k8s/")
                || lowerPath.startsWith("kubernetes/") || lowerPath.contains("/kubernetes/")
                || lowerPath.startsWith("helm/") || lowerPath.contains("/helm/")
                || lowerPath.startsWith("manifests/") || lowerPath.contains("/manifests/")
                || lowerPath.startsWith("deploy/") || lowerPath.contains("/deploy/"))) {
            return true;
        }
        return false;
    }

    private boolean isComposeFile(String fileName) {
        return fileName.equals("docker-compose.yml")
                || fileName.equals("docker-compose.yaml")
                || fileName.equals("compose.yml")
                || fileName.equals("compose.yaml");
    }

    private String extractExtension(String lowerPath) {
        int lastSlash = lowerPath.lastIndexOf('/');
        int lastDot = lowerPath.lastIndexOf('.');
        if (lastDot <= lastSlash || lastDot == lowerPath.length() - 1) {
            return "";
        }
        return lowerPath.substring(lastDot);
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
        if (isToyPenalized(repo, tree)) {
            return "compact 0.45x";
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

    enum SourceEcosystem {
        JVM,
        JS_TS,
        PYTHON,
        GO,
        DOTNET,
        RUST,
        DART,
        SWIFT
    }

    record RepoTreeSignals(
            int testFileCount,
            String sampleTestPath,
            boolean hasSubstantialReadme,
            String composePath,
            String tsconfigPath,
            int engineeringFileCount,
            long totalEngineeringBytes,
            Set<SourceEcosystem> sourceEcosystems) {

        boolean passesEngineeringGate() {
            return engineeringFileCount >= MIN_ENGINEERING_FILES
                    && totalEngineeringBytes >= MIN_ENGINEERING_BYTES;
        }

        boolean isToySized() {
            return engineeringFileCount < MATURE_MIN_ENGINEERING_FILES
                    || totalEngineeringBytes < MATURE_MIN_ENGINEERING_BYTES;
        }
    }

    public record RepoScanOutput(
            List<String> scannedRepositories,
            List<DetectedSkillSignal> signals,
            GitHubRepoClient.GitHubAccountMetrics accountMetrics) {
        public RepoScanOutput(List<String> scannedRepositories, List<DetectedSkillSignal> signals) {
            this(scannedRepositories, signals, GitHubRepoClient.GitHubAccountMetrics.EMPTY);
        }
    }
}
