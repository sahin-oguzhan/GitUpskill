package com.gitupskill.scanner;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.domain.DetectedSkillSignal;
import com.gitupskill.scanner.parser.PackageJsonParser;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RepoScannerQualityTest {

    @Test
    void penalizesForkedReposAndRewardsOriginalTestedDocumentedRepos() {
        GitHubRepoClient repoClient = mock(GitHubRepoClient.class);
        ScannerProperties properties = new ScannerProperties();
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);

        RepoScannerEngine engine = new RepoScannerEngine(
                repoClient,
                List.of(new PackageJsonParser(new ObjectMapper())),
                properties,
                fixedClock);

        GitHubUsername user = GitHubUsername.parse("craftsman");
        GitHubRepoClient.GitHubRepoSummary originalRepo = new GitHubRepoClient.GitHubRepoSummary(
                "original-app", "main", false, false, Instant.parse("2026-11-15T10:00:00Z"), 42);
        GitHubRepoClient.GitHubRepoSummary forkedRepo = new GitHubRepoClient.GitHubRepoSummary(
                "forked-app", "main", true, false, Instant.parse("2026-11-15T10:00:00Z"), 500);

        when(repoClient.listPublicRepositories(eq(user), isNull(), anyInt()))
                .thenReturn(List.of(originalRepo, forkedRepo));

        when(repoClient.listRepositoryFiles(eq(user), eq("original-app"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("package.json", 500),
                        new GitHubRepoClient.RepoTreeEntry("tsconfig.json", 300),
                        new GitHubRepoClient.RepoTreeEntry("README.md", 1200),
                        new GitHubRepoClient.RepoTreeEntry("docker-compose.yml", 600),
                        new GitHubRepoClient.RepoTreeEntry("src/index.ts", 1400),
                        new GitHubRepoClient.RepoTreeEntry("src/app.test.ts", 400),
                        new GitHubRepoClient.RepoTreeEntry("src/auth.spec.ts", 400),
                        new GitHubRepoClient.RepoTreeEntry("src/card.test.tsx", 400),
                        new GitHubRepoClient.RepoTreeEntry("src/tree.test.tsx", 400)
                ));

        when(repoClient.listRepositoryFiles(eq(user), eq("forked-app"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("package.json", 500),
                        new GitHubRepoClient.RepoTreeEntry("src/index.ts", 1200),
                        new GitHubRepoClient.RepoTreeEntry("src/util.ts", 900)
                ));

        String pkgJson = "{\"devDependencies\":{\"typescript\":\"5.8.0\"}}";
        when(repoClient.fetchFileContent(eq(user), eq("original-app"), eq("package.json"), isNull(), anyInt()))
                .thenReturn(Optional.of(pkgJson));
        when(repoClient.fetchFileContent(eq(user), eq("original-app"), eq("tsconfig.json"), isNull(), anyInt()))
                .thenReturn(Optional.of("{\"compilerOptions\":{\"strict\":true}}"));
        when(repoClient.fetchFileContent(eq(user), eq("forked-app"), eq("package.json"), isNull(), anyInt()))
                .thenReturn(Optional.of(pkgJson));

        RepoScannerEngine.RepoScanOutput output = engine.scanUserRepositories(user, null);

        DetectedSkillSignal originalTs = output.signals().stream()
                .filter(s -> s.repositoryName().equals("original-app") && s.skillId().equals("typescript"))
                .findFirst()
                .orElseThrow();
        DetectedSkillSignal forkedTs = output.signals().stream()
                .filter(s -> s.repositoryName().equals("forked-app") && s.skillId().equals("typescript"))
                .findFirst()
                .orElseThrow();

        // Original repo gets quality boost (4 tests + strict TS + README + compose + active + 42 stars -> capped 1.45x)
        assertThat(originalTs.totalPoints()).isGreaterThanOrEqualTo(280);
        assertThat(originalTs.evidenceSummary()).contains("4 tests").contains("strict TS");

        // Forked repo receives strict 0.25x penalty (240 * 0.25 = 60)
        assertThat(forkedTs.totalPoints()).isEqualTo(60);
        assertThat(forkedTs.evidenceSummary()).contains("fork 0.25x");

        // Original repo also emits tree-level automated-testing and docker signals
        assertThat(output.signals().stream()
                .filter(s -> s.repositoryName().equals("original-app"))
                .map(DetectedSkillSignal::skillId))
                .contains("automated-testing", "docker");
    }

    @Test
    void exemptsStarredMicroPackagesFromToyPenaltyAndDetectsSwiftRepos() {
        GitHubRepoClient repoClient = mock(GitHubRepoClient.class);
        ScannerProperties properties = new ScannerProperties();
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);

        RepoScannerEngine engine = new RepoScannerEngine(
                repoClient,
                List.of(new PackageJsonParser(new ObjectMapper())),
                properties,
                fixedClock);

        GitHubUsername user = GitHubUsername.parse("sindresorhus");
        GitHubRepoClient.GitHubRepoSummary microNpm = new GitHubRepoClient.GitHubRepoSummary(
                "chalk", "main", false, false, Instant.parse("2026-11-20T10:00:00Z"), 22000);
        GitHubRepoClient.GitHubRepoSummary swiftApp = new GitHubRepoClient.GitHubRepoSummary(
                "dato", "main", false, false, Instant.parse("2026-11-20T10:00:00Z"), 1500);

        when(repoClient.listPublicRepositories(eq(user), isNull(), anyInt()))
                .thenReturn(List.of(microNpm, swiftApp));

        // Small focused npm module (<3000 bytes, <4 engineering files) with high stars
        when(repoClient.listRepositoryFiles(eq(user), eq("chalk"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("package.json", 450),
                        new GitHubRepoClient.RepoTreeEntry("readme.md", 1800),
                        new GitHubRepoClient.RepoTreeEntry("source/index.js", 1100),
                        new GitHubRepoClient.RepoTreeEntry("test/chalk.test.js", 800)
                ));
        when(repoClient.fetchFileContent(eq(user), eq("chalk"), eq("package.json"), isNull(), anyInt()))
                .thenReturn(Optional.of("{\"type\":\"module\",\"devDependencies\":{\"ava\":\"6.0.0\"}}"));

        when(repoClient.listRepositoryFiles(eq(user), eq("dato"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("Package.swift", 600),
                        new GitHubRepoClient.RepoTreeEntry("Sources/DatoApp.swift", 2200),
                        new GitHubRepoClient.RepoTreeEntry("Sources/CalendarView.swift", 1800),
                        new GitHubRepoClient.RepoTreeEntry("Tests/DatoTests.swift", 600)
                ));

        RepoScannerEngine.RepoScanOutput output = engine.scanUserRepositories(user, null);

        DetectedSkillSignal chalkTs = output.signals().stream()
                .filter(s -> s.repositoryName().equals("chalk") && s.skillId().equals("typescript"))
                .findFirst()
                .orElseThrow();
        assertThat(chalkTs.evidenceSummary()).doesNotContain("compact 0.45x");
        assertThat(chalkTs.totalPoints()).isGreaterThan(350);

        assertThat(output.signals().stream()
                .filter(s -> s.repositoryName().equals("dato"))
                .map(DetectedSkillSignal::skillId))
                .contains("mobile-cross");
    }
}
