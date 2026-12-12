package com.gitupskill.scan;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.persistence.InMemoryGitUpskillPersistenceAdapter;
import com.gitupskill.persistence.GitUpskillPersistencePort;
import com.gitupskill.scanner.GitHubRepoClient;
import com.gitupskill.security.JwtTokenService;
import com.gitupskill.security.oauth.GitHubOAuthSessionStore;
import com.gitupskill.security.ratelimit.RateLimitStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase3ScanApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RateLimitStore rateLimitStore;

    @Autowired
    private GitUpskillPersistencePort persistencePort;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private GitHubOAuthSessionStore oauthSessionStore;

    @MockitoBean
    private GitHubRepoClient gitHubRepoClient;

    @BeforeEach
    void resetState() {
        rateLimitStore.clear();
        if (persistencePort instanceof InMemoryGitUpskillPersistenceAdapter mem) {
            mem.clear();
        }
    }

    @Test
    void scansPublicReposWithoutLoginComputesXpAndBossQuestsAndPersistsSnapshot() throws Exception {
        GitHubUsername target = GitHubUsername.parse("sahin-oguzhan");

        when(gitHubRepoClient.listPublicRepositories(eq(target), isNull(), anyInt()))
                .thenReturn(List.of(new GitHubRepoClient.GitHubRepoSummary("GitUpskill", "main", false, false)));

        when(gitHubRepoClient.listRepositoryFiles(eq(target), eq("GitUpskill"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("backend/pom.xml", 3000),
                        new GitHubRepoClient.RepoTreeEntry("backend/src/main/java/com/gitupskill/App.java", 1800),
                        new GitHubRepoClient.RepoTreeEntry("backend/src/main/java/com/gitupskill/ScanService.java", 2400),
                        new GitHubRepoClient.RepoTreeEntry("frontend/package.json", 1200),
                        new GitHubRepoClient.RepoTreeEntry("frontend/src/app/page.tsx", 1600),
                        new GitHubRepoClient.RepoTreeEntry("backend/Dockerfile", 600),
                        new GitHubRepoClient.RepoTreeEntry("infra/k8s/hpa.yaml", 700),
                        new GitHubRepoClient.RepoTreeEntry(".github/workflows/ci.yml", 800),
                        new GitHubRepoClient.RepoTreeEntry("infra/terraform/s3.tf", 900)
                ));

        when(gitHubRepoClient.fetchFileContent(eq(target), eq("GitUpskill"), eq("backend/pom.xml"), isNull(), anyInt()))
                .thenReturn(Optional.of("""
                        <project>
                          <properties><java.version>21</java.version></properties>
                          <dependencies>
                            <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
                            <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-security</artifactId></dependency>
                            <dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId></dependency>
                            <dependency><groupId>org.springframework.kafka</groupId><artifactId>spring-kafka</artifactId></dependency>
                          </dependencies>
                        </project>
                        """));

        when(gitHubRepoClient.fetchFileContent(eq(target), eq("GitUpskill"), eq("frontend/package.json"), isNull(), anyInt()))
                .thenReturn(Optional.of("""
                        {
                          "dependencies": { "next": "15.5.0", "react": "19.0.0", "tailwindcss": "3.4.17" },
                          "devDependencies": { "typescript": "5.8.0" }
                        }
                        """));

        when(gitHubRepoClient.fetchFileContent(eq(target), eq("GitUpskill"), eq("backend/Dockerfile"), isNull(), anyInt()))
                .thenReturn(Optional.of("""
                        FROM eclipse-temurin:21-jdk-alpine AS build
                        FROM eclipse-temurin:21-jre-alpine AS runtime
                        USER gitupskill
                        """));

        when(gitHubRepoClient.fetchFileContent(eq(target), eq("GitUpskill"), eq("infra/k8s/hpa.yaml"), isNull(), anyInt()))
                .thenReturn(Optional.of("""
                        apiVersion: autoscaling/v2
                        kind: HorizontalPodAutoscaler
                        """));

        when(gitHubRepoClient.fetchFileContent(eq(target), eq("GitUpskill"), eq(".github/workflows/ci.yml"), isNull(), anyInt()))
                .thenReturn(Optional.of("""
                        jobs:
                          build:
                            steps:
                              - run: ./mvnw clean test
                        """));

        when(gitHubRepoClient.fetchFileContent(eq(target), eq("GitUpskill"), eq("infra/terraform/s3.tf"), isNull(), anyInt()))
                .thenReturn(Optional.of("""
                        provider "aws" {}
                        resource "aws_s3_bucket_public_access_block" "assets" {}
                        """));

        // 1. Trigger public zero-login scan
        mockMvc.perform(post("/api/v1/scans")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.10");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"sahin-oguzhan\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.githubUsername").value("sahin-oguzhan"))
                .andExpect(jsonPath("$.canonicalUsername").value("sahin-oguzhan"))
                .andExpect(jsonPath("$.totalXp", greaterThan(750)))
                .andExpect(jsonPath("$.level", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.characterRank.code").value("BRONZE"))
                .andExpect(jsonPath("$.unlockedNodesCount", greaterThanOrEqualTo(12)))
                .andExpect(jsonPath("$.scannedRepositories", hasSize(1)))
                .andExpect(jsonPath("$.nodes", hasSize(31)))
                .andExpect(jsonPath("$.bossQuests").isArray())
                .andExpect(jsonPath("$.bossQuests[0].bossTitle").isNotEmpty());

        // 2. Subsequent GET /tree retrieves the persisted snapshot without re-scanning
        mockMvc.perform(get("/api/v1/public/github/SAHIN-OGUZHAN/tree")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.11");
                            return req;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canonicalUsername").value("sahin-oguzhan"))
                .andExpect(jsonPath("$.characterRank.code").value("BRONZE"));
    }

    @Test
    void forwardsOptionalOAuthServerTokenWithoutLeakingItInResponse() throws Exception {
        GitHubUsername target = GitHubUsername.parse("octocat");
        JwtTokenService.IssuedToken issued = jwtTokenService.issueToken("99", target, null);
        String secretUpstreamToken = "gho_server_only_token_xyz";
        oauthSessionStore.store(issued.tokenId(), secretUpstreamToken);

        when(gitHubRepoClient.listPublicRepositories(eq(target), eq(secretUpstreamToken), anyInt()))
                .thenReturn(List.of());

        mockMvc.perform(post("/api/v1/scans")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.12");
                            return req;
                        })
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + issued.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"octocat\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.characterRank.code").value("BRONZE"))
                .andExpect(jsonPath("$.characterRank.titleTr").value("Bronze"))
                .andExpect(content().string(not(containsString(secretUpstreamToken))));

        verify(gitHubRepoClient).listPublicRepositories(eq(target), eq(secretUpstreamToken), anyInt());
    }

    @Test
    void returnsCatalogAndCleanErrorsForUnknownOrRateLimitedGithubUsers() throws Exception {
        mockMvc.perform(get("/api/v1/public/catalog")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.13");
                            return req;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodes", hasSize(31)))
                .andExpect(jsonPath("$.ranks", hasSize(6)))
                .andExpect(jsonPath("$.ranks[0].titleTr").value("Bronze"))
                .andExpect(jsonPath("$.ranks[1].titleTr").value("Silver"))
                .andExpect(jsonPath("$.ranks[2].titleTr").value("Gold"))
                .andExpect(jsonPath("$.ranks[3].titleTr").value("Platinum"))
                .andExpect(jsonPath("$.ranks[4].titleTr").value("Diamond"))
                .andExpect(jsonPath("$.ranks[5].titleTr").value("Grand Architect"));

        mockMvc.perform(get("/api/v1/public/github/never-scanned/tree")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.13");
                            return req;
                        }))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("GitUpskill Not Found"));

        GitHubUsername missing = GitHubUsername.parse("ghost-user-404");
        when(gitHubRepoClient.listPublicRepositories(eq(missing), isNull(), anyInt()))
                .thenThrow(new GitHubRepoClient.GitHubUserNotFoundException("ghost-user-404"));

        mockMvc.perform(post("/api/v1/scans")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.14");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"ghost-user-404\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("GitHub User Not Found"));

        mockMvc.perform(post("/api/v1/scans")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.16");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"GitHub\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Unsupported GitHub Account"));

        GitHubUsername rateLimited = GitHubUsername.parse("busy-user");
        when(gitHubRepoClient.listPublicRepositories(eq(rateLimited), isNull(), anyInt()))
                .thenThrow(new GitHubRepoClient.GitHubUpstreamRateLimitException(
                        "rate limit", 429, 120L, "0", false, "busy-user"));

        mockMvc.perform(post("/api/v1/scans")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.15");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"busy-user\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "120"))
                .andExpect(jsonPath("$.title").value("GitHub API Rate Limit Reached"))
                .andExpect(jsonPath("$.retryAfterSeconds").value(120))
                .andExpect(jsonPath("$.detail").value("GitHub API rate limit reached. Try again in about 2 minutes."));
    }

    @Test
    void returnsCachedSnapshotWithin24HoursWithoutCallingGitHubAgain() throws Exception {
        GitHubUsername target = GitHubUsername.parse("cached-dev");
        when(gitHubRepoClient.listPublicRepositories(eq(target), isNull(), anyInt()))
                .thenReturn(List.of(new GitHubRepoClient.GitHubRepoSummary("demo", "main", false, false)));
        when(gitHubRepoClient.listRepositoryFiles(eq(target), eq("demo"), eq("main"), isNull()))
                .thenReturn(List.of(new GitHubRepoClient.RepoTreeEntry("package.json", 120)));
        when(gitHubRepoClient.fetchFileContent(eq(target), eq("demo"), eq("package.json"), isNull(), anyInt()))
                .thenReturn(Optional.of("{\"dependencies\":{\"react\":\"19.0.0\"}}"));

        mockMvc.perform(post("/api/v1/scans")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.20");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"cached-dev\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canonicalUsername").value("cached-dev"));

        mockMvc.perform(post("/api/v1/scans")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.21");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"CACHED-DEV\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canonicalUsername").value("cached-dev"));

        verify(gitHubRepoClient).listPublicRepositories(eq(target), isNull(), anyInt());
    }
}
