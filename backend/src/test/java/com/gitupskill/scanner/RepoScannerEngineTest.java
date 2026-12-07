package com.gitupskill.scanner;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.domain.DetectedSkillSignal;
import com.gitupskill.scanner.parser.GitHubWorkflowParser;
import com.gitupskill.scanner.parser.KubernetesManifestParser;
import com.gitupskill.scanner.parser.PackageJsonParser;
import com.gitupskill.scanner.parser.PomXmlParser;
import com.gitupskill.scanner.parser.PythonManifestParser;
import com.gitupskill.scanner.parser.TerraformParser;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RepoScannerEngineTest {

    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);

    private RepoScannerEngine createEngine(GitHubRepoClient repoClient) {
        return new RepoScannerEngine(
                repoClient,
                List.of(
                        new PackageJsonParser(new ObjectMapper()),
                        new PomXmlParser(),
                        new PythonManifestParser(),
                        new TerraformParser(),
                        new KubernetesManifestParser(),
                        new GitHubWorkflowParser()),
                new ScannerProperties(),
                fixedClock);
    }

    @Test
    void blocksEmptyPackageJsonOnlyShellRepo() {
        GitHubRepoClient repoClient = mock(GitHubRepoClient.class);
        RepoScannerEngine engine = createEngine(repoClient);
        GitHubUsername user = GitHubUsername.parse("manifest-farmer");

        when(repoClient.listPublicRepositories(eq(user), isNull(), anyInt()))
                .thenReturn(List.of(new GitHubRepoClient.GitHubRepoSummary("fake-xp", "main", false, false)));
        when(repoClient.listRepositoryFiles(eq(user), eq("fake-xp"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("package.json", 4200),
                        new GitHubRepoClient.RepoTreeEntry("README.md", 1500),
                        // Ignored node_modules files must NOT count as real user code
                        new GitHubRepoClient.RepoTreeEntry("node_modules/react/index.js", 50000),
                        // Tiny 20-byte stub must NOT pass >50B meaningful file threshold
                        new GitHubRepoClient.RepoTreeEntry("src/empty.ts", 20)
                ));
        when(repoClient.fetchFileContent(eq(user), eq("fake-xp"), eq("package.json"), isNull(), anyInt()))
                .thenReturn(Optional.of("{\"dependencies\":{\"next\":\"15.0.0\",\"react\":\"19.0.0\",\"typescript\":\"5.8.0\"}}"));

        RepoScannerEngine.RepoScanOutput output = engine.scanUserRepositories(user, null);
        assertThat(output.signals()).isEmpty();
    }

    @Test
    void rejectsZeroByteAndStubFakeTestFiles() {
        GitHubRepoClient repoClient = mock(GitHubRepoClient.class);
        RepoScannerEngine engine = createEngine(repoClient);
        GitHubUsername user = GitHubUsername.parse("fake-tester");

        when(repoClient.listPublicRepositories(eq(user), isNull(), anyInt()))
                .thenReturn(List.of(new GitHubRepoClient.GitHubRepoSummary("app", "main", false, false)));
        when(repoClient.listRepositoryFiles(eq(user), eq("app"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("package.json", 600),
                        new GitHubRepoClient.RepoTreeEntry("src/index.ts", 1400),
                        new GitHubRepoClient.RepoTreeEntry("src/api.ts", 1400),
                        new GitHubRepoClient.RepoTreeEntry("src/ui.tsx", 1200),
                        new GitHubRepoClient.RepoTreeEntry("src/state.ts", 900),
                        // 0-byte and <150B fake test stubs must NOT award test bonus or automated-testing!
                        new GitHubRepoClient.RepoTreeEntry("src/fake1.test.ts", 0),
                        new GitHubRepoClient.RepoTreeEntry("src/fake2.spec.ts", 45),
                        new GitHubRepoClient.RepoTreeEntry("src/fake3.test.tsx", 120)
                ));
        when(repoClient.fetchFileContent(eq(user), eq("app"), eq("package.json"), isNull(), anyInt()))
                .thenReturn(Optional.of("{\"devDependencies\":{\"typescript\":\"5.8.0\"}}"));

        RepoScannerEngine.RepoScanOutput output = engine.scanUserRepositories(user, null);
        assertThat(output.signals()).hasSize(1);
        DetectedSkillSignal tsSignal = output.signals().getFirst();
        assertThat(tsSignal.skillId()).isEqualTo("typescript");
        // No test bonus applied -> exact base 200 + 40 TS bonus = 240
        assertThat(tsSignal.totalPoints()).isEqualTo(240);
        assertThat(tsSignal.evidenceSummary()).doesNotContain("tests");
    }

    @Test
    void unlocksJsTsRootForPureVanillaJsViteReactAndRewardsStrictTypeScriptHigher() {
        GitHubRepoClient repoClient = mock(GitHubRepoClient.class);
        RepoScannerEngine engine = createEngine(repoClient);
        GitHubUsername user = GitHubUsername.parse("frontend-dev");

        when(repoClient.listPublicRepositories(eq(user), isNull(), anyInt()))
                .thenReturn(List.of(
                        new GitHubRepoClient.GitHubRepoSummary("vanilla-vite-react", "main", false, false),
                        new GitHubRepoClient.GitHubRepoSummary("strict-ts-react", "main", false, false)
                ));

        when(repoClient.listRepositoryFiles(eq(user), eq("vanilla-vite-react"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("package.json", 600),
                        new GitHubRepoClient.RepoTreeEntry("src/main.jsx", 1100),
                        new GitHubRepoClient.RepoTreeEntry("src/App.jsx", 1300),
                        new GitHubRepoClient.RepoTreeEntry("src/api.js", 900),
                        new GitHubRepoClient.RepoTreeEntry("src/utils.js", 700)
                ));
        when(repoClient.fetchFileContent(eq(user), eq("vanilla-vite-react"), eq("package.json"), isNull(), anyInt()))
                .thenReturn(Optional.of("{\"type\":\"module\",\"dependencies\":{\"react\":\"19.0.0\"},\"devDependencies\":{\"vite\":\"6.0.0\"}}"));

        when(repoClient.listRepositoryFiles(eq(user), eq("strict-ts-react"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("package.json", 700),
                        new GitHubRepoClient.RepoTreeEntry("tsconfig.json", 350),
                        new GitHubRepoClient.RepoTreeEntry("src/main.tsx", 1100),
                        new GitHubRepoClient.RepoTreeEntry("src/App.tsx", 1300),
                        new GitHubRepoClient.RepoTreeEntry("src/api.ts", 900),
                        new GitHubRepoClient.RepoTreeEntry("src/utils.ts", 700)
                ));
        when(repoClient.fetchFileContent(eq(user), eq("strict-ts-react"), eq("package.json"), isNull(), anyInt()))
                .thenReturn(Optional.of("{\"type\":\"module\",\"dependencies\":{\"react\":\"19.0.0\",\"zod\":\"3.24.0\"},\"devDependencies\":{\"typescript\":\"5.8.0\",\"vite\":\"6.0.0\"}}"));
        when(repoClient.fetchFileContent(eq(user), eq("strict-ts-react"), eq("tsconfig.json"), isNull(), anyInt()))
                .thenReturn(Optional.of("{\"compilerOptions\":{\"strict\":true}}"));

        RepoScannerEngine.RepoScanOutput output = engine.scanUserRepositories(user, null);

        DetectedSkillSignal jsRoot = output.signals().stream()
                .filter(s -> s.repositoryName().equals("vanilla-vite-react") && s.skillId().equals("typescript"))
                .findFirst()
                .orElseThrow();
        DetectedSkillSignal jsReact = output.signals().stream()
                .filter(s -> s.repositoryName().equals("vanilla-vite-react") && s.skillId().equals("react"))
                .findFirst()
                .orElseThrow();
        DetectedSkillSignal tsRoot = output.signals().stream()
                .filter(s -> s.repositoryName().equals("strict-ts-react") && s.skillId().equals("typescript"))
                .findFirst()
                .orElseThrow();

        // Pure JS Vite/React unlocks both JavaScript/TypeScript root & React
        assertThat(jsRoot.totalPoints()).isEqualTo(210);
        assertThat(jsReact.totalPoints()).isGreaterThan(0);

        // Strict TypeScript + Zod + strict tsconfig earns a clear Type-Safety advantage over plain JS
        assertThat(tsRoot.totalPoints()).isGreaterThan(jsRoot.totalPoints() + 80);
        assertThat(tsRoot.evidenceSummary()).contains("strict tsconfig");
    }

    @Test
    void allowsPureTerraformAndKubernetesDevOpsRepoWithoutSourceCodeFalsePositives() {
        GitHubRepoClient repoClient = mock(GitHubRepoClient.class);
        RepoScannerEngine engine = createEngine(repoClient);
        GitHubUsername user = GitHubUsername.parse("devops-guru");

        when(repoClient.listPublicRepositories(eq(user), isNull(), anyInt()))
                .thenReturn(List.of(new GitHubRepoClient.GitHubRepoSummary(
                        "cloud-platform", "main", false, false, Instant.parse("2026-11-20T10:00:00Z"), 15)));
        when(repoClient.listRepositoryFiles(eq(user), eq("cloud-platform"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("infra/terraform/main.tf", 1400),
                        new GitHubRepoClient.RepoTreeEntry("infra/terraform/s3.tf", 1200),
                        new GitHubRepoClient.RepoTreeEntry("infra/k8s/deployment.yaml", 1100),
                        new GitHubRepoClient.RepoTreeEntry(".github/workflows/infra-ci.yml", 900)
                ));
        when(repoClient.fetchFileContent(eq(user), eq("cloud-platform"), eq("infra/terraform/main.tf"), isNull(), anyInt()))
                .thenReturn(Optional.of("terraform { required_version = \">= 1.6\" }\nprovider \"aws\" { region = \"eu-central-1\" }"));
        when(repoClient.fetchFileContent(eq(user), eq("cloud-platform"), eq("infra/terraform/s3.tf"), isNull(), anyInt()))
                .thenReturn(Optional.of("resource \"aws_s3_bucket_public_access_block\" \"b\" {}"));
        when(repoClient.fetchFileContent(eq(user), eq("cloud-platform"), eq("infra/k8s/deployment.yaml"), isNull(), anyInt()))
                .thenReturn(Optional.of("apiVersion: apps/v1\nkind: Deployment\nmetadata:\n  name: api\n"));
        when(repoClient.fetchFileContent(eq(user), eq("cloud-platform"), eq(".github/workflows/infra-ci.yml"), isNull(), anyInt()))
                .thenReturn(Optional.of("jobs:\n  plan:\n    steps:\n      - run: terraform validate\n"));

        RepoScannerEngine.RepoScanOutput output = engine.scanUserRepositories(user, null);
        Set<String> skills = output.signals().stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet());
        assertThat(skills).contains("terraform", "aws-cloud", "kubernetes", "github-actions");
    }

    @Test
    void enforcesEcosystemSourceCouplingAndScalesTinyToyReposAtZeroPointFortyFive() {
        GitHubRepoClient repoClient = mock(GitHubRepoClient.class);
        RepoScannerEngine engine = createEngine(repoClient);
        GitHubUsername user = GitHubUsername.parse("poly-check");

        // Repo 1: Has pom.xml + package.json + pyproject.toml, but ONLY real .py source files (tiny toy repo: 2 files, 1200B)
        when(repoClient.listPublicRepositories(eq(user), isNull(), anyInt()))
                .thenReturn(List.of(
                        new GitHubRepoClient.GitHubRepoSummary("tiny-py", "main", false, false),
                        new GitHubRepoClient.GitHubRepoSummary("prod-java", "main", false, false,
                                Instant.parse("2026-11-25T10:00:00Z"), 25)
                ));

        when(repoClient.listRepositoryFiles(eq(user), eq("tiny-py"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("pom.xml", 1500),
                        new GitHubRepoClient.RepoTreeEntry("package.json", 800),
                        new GitHubRepoClient.RepoTreeEntry("pyproject.toml", 600),
                        new GitHubRepoClient.RepoTreeEntry("app/main.py", 700),
                        new GitHubRepoClient.RepoTreeEntry("app/routes.py", 500)
                ));
        when(repoClient.fetchFileContent(eq(user), eq("tiny-py"), eq("pyproject.toml"), isNull(), anyInt()))
                .thenReturn(Optional.of("[project]\ndependencies = [\"fastapi\"]"));

        // Repo 2: Mature production Java repo with real .java files and >=150B JUnit tests
        when(repoClient.listRepositoryFiles(eq(user), eq("prod-java"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("pom.xml", 2500),
                        new GitHubRepoClient.RepoTreeEntry("README.md", 1600),
                        new GitHubRepoClient.RepoTreeEntry("src/main/java/App.java", 1400),
                        new GitHubRepoClient.RepoTreeEntry("src/main/java/Service.java", 1800),
                        new GitHubRepoClient.RepoTreeEntry("src/main/java/Controller.java", 1200),
                        new GitHubRepoClient.RepoTreeEntry("src/test/java/ServiceTest.java", 950)
                ));
        when(repoClient.fetchFileContent(eq(user), eq("prod-java"), eq("pom.xml"), isNull(), anyInt()))
                .thenReturn(Optional.of("<project><properties><java.version>21</java.version></properties></project>"));

        RepoScannerEngine.RepoScanOutput output = engine.scanUserRepositories(user, null);

        // tiny-py must reject pom.xml (no .java/.kt) and package.json (no .js/.ts), keep only Python at 0.45x!
        List<DetectedSkillSignal> tinySignals = output.signals().stream()
                .filter(s -> s.repositoryName().equals("tiny-py"))
                .toList();
        assertThat(tinySignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .containsExactlyInAnyOrder("python-core", "python-web");
        assertThat(tinySignals).allSatisfy(s -> assertThat(s.evidenceSummary()).contains("compact 0.45x"));

        // prod-java earns full mature quality multiplier (> 1.25x) + automated-testing from real 950B ServiceTest.java
        DetectedSkillSignal javaSignal = output.signals().stream()
                .filter(s -> s.repositoryName().equals("prod-java") && s.skillId().equals("java-core"))
                .findFirst()
                .orElseThrow();
        assertThat(javaSignal.totalPoints()).isGreaterThan(300);
        assertThat(javaSignal.evidenceSummary()).contains("1 tests").contains("docs");
    }
}
