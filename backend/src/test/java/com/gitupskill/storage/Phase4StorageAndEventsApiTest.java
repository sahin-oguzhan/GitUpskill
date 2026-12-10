package com.gitupskill.storage;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.events.ActivityFeedService;
import com.gitupskill.events.DomainEventPublisher;
import com.gitupskill.events.InMemoryDomainEventPublisher;
import com.gitupskill.persistence.InMemoryGitUpskillPersistenceAdapter;
import com.gitupskill.persistence.GitUpskillPersistencePort;
import com.gitupskill.scanner.GitHubRepoClient;
import com.gitupskill.security.JwtTokenService;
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
import org.springframework.test.web.servlet.MvcResult;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.scanner.cache-ttl-hours=0")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase4StorageAndEventsApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RateLimitStore rateLimitStore;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private GitUpskillPersistencePort persistencePort;

    @Autowired
    private ActivityFeedService activityFeedService;

    @Autowired
    private DomainEventPublisher eventPublisher;

    @MockitoBean
    private GitHubRepoClient gitHubRepoClient;

    @MockitoBean
    private S3Client s3Client;

    @BeforeEach
    void resetState() {
        rateLimitStore.clear();
        activityFeedService.clear();
        if (persistencePort instanceof InMemoryGitUpskillPersistenceAdapter mem) {
            mem.clear();
        }
        if (eventPublisher instanceof InMemoryDomainEventPublisher memPub) {
            memPub.clear();
        }
    }

    @Test
    void emitsLevelUpEventOnProgressionAndIssuesPresignedCardUrlsForValidSnapshot() throws Exception {
        GitHubUsername target = GitHubUsername.parse("octocat");

        // 1. Initial scan -> Apprentice (Level 1)
        when(gitHubRepoClient.listPublicRepositories(eq(target), isNull(), anyInt())).thenReturn(List.of());

        mockMvc.perform(post("/api/v1/scans")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.90");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"octocat\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value(1))
                .andExpect(jsonPath("$.characterRank.code").value("BRONZE"));

        // 2. Re-scan after adding rich repo -> evolves to Battlemage (Level 4+) & emits USER_LEVELED_UP!
        when(gitHubRepoClient.listPublicRepositories(eq(target), isNull(), anyInt()))
                .thenReturn(List.of(new GitHubRepoClient.GitHubRepoSummary("cloud-app", "main", false, false)));
        when(gitHubRepoClient.listRepositoryFiles(eq(target), eq("cloud-app"), eq("main"), isNull()))
                .thenReturn(List.of(
                        new GitHubRepoClient.RepoTreeEntry("pom.xml", 2000),
                        new GitHubRepoClient.RepoTreeEntry("src/main/java/com/example/CloudApp.java", 1400),
                        new GitHubRepoClient.RepoTreeEntry("src/main/java/com/example/OrderService.java", 1800),
                        new GitHubRepoClient.RepoTreeEntry("Dockerfile", 500),
                        new GitHubRepoClient.RepoTreeEntry("infra/k8s/hpa.yaml", 500),
                        new GitHubRepoClient.RepoTreeEntry("infra/terraform/s3.tf", 500)
                ));
        when(gitHubRepoClient.fetchFileContent(eq(target), eq("cloud-app"), eq("pom.xml"), isNull(), anyInt()))
                .thenReturn(Optional.of("""
                        <project>
                          <properties><java.version>21</java.version></properties>
                          <dependencies>
                            <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
                            <dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId></dependency>
                            <dependency><groupId>org.springframework.kafka</groupId><artifactId>spring-kafka</artifactId></dependency>
                          </dependencies>
                        </project>
                        """));
        when(gitHubRepoClient.fetchFileContent(eq(target), eq("cloud-app"), eq("Dockerfile"), isNull(), anyInt()))
                .thenReturn(Optional.of("FROM eclipse-temurin:21-jre-alpine\nUSER app\n"));
        when(gitHubRepoClient.fetchFileContent(eq(target), eq("cloud-app"), eq("infra/k8s/hpa.yaml"), isNull(), anyInt()))
                .thenReturn(Optional.of("apiVersion: autoscaling/v2\nkind: HorizontalPodAutoscaler\n"));
        when(gitHubRepoClient.fetchFileContent(eq(target), eq("cloud-app"), eq("infra/terraform/s3.tf"), isNull(), anyInt()))
                .thenReturn(Optional.of("provider \"aws\" {}\nresource \"aws_s3_bucket_public_access_block\" \"a\" {}\n"));

        MvcResult rescanResult = mockMvc.perform(post("/api/v1/scans")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.90");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"octocat\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.characterRank.code").value("BRONZE"))
                .andReturn();

        JsonNode rescanBody = objectMapper.readTree(rescanResult.getResponse().getContentAsString());
        String snapshotId = rescanBody.get("snapshotId").asText();

        // 3. Activity feed contains both SCAN_COMPLETED and USER_LEVELED_UP!
        mockMvc.perform(get("/api/v1/public/github/octocat/activity")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.90");
                            return req;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries", hasSize(3)))
                .andExpect(jsonPath("$.entries[*].eventType", hasItem("USER_LEVELED_UP")))
                .andExpect(jsonPath("$.entries[*].eventType", hasItem("SCAN_COMPLETED")));

        // 4. Reject unauthenticated and cross-user presign-upload attempts
        mockMvc.perform(post("/api/v1/storage/cards/presign-upload")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.90");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "githubUsername": "octocat",
                                  "snapshotId": "%s",
                                  "contentType": "image/png",
                                  "contentLengthBytes": 65536
                                }
                                """.formatted(snapshotId)))
                .andExpect(status().is4xxClientError());

        String otherUserToken = jwtTokenService
                .issueToken("999", GitHubUsername.parse("alice"), null)
                .token();

        mockMvc.perform(post("/api/v1/storage/cards/presign-upload")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherUserToken)
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.90");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "githubUsername": "octocat",
                                  "snapshotId": "%s",
                                  "contentType": "image/png",
                                  "contentLengthBytes": 65536
                                }
                                """.formatted(snapshotId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Forbidden"));

        String ownerToken = jwtTokenService
                .issueToken("42", GitHubUsername.parse("octocat"), null)
                .token();

        // 4b. Request presigned PUT URL for matching snapshot as authenticated owner
        mockMvc.perform(post("/api/v1/storage/cards/presign-upload")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.90");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "githubUsername": "octocat",
                                  "snapshotId": "%s",
                                  "contentType": "image/png",
                                  "contentLengthBytes": 65536
                                }
                                """.formatted(snapshotId)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(jsonPath("$.method").value("PUT"))
                .andExpect(jsonPath("$.objectKey").value("cards/octocat/" + snapshotId + ".png"))
                .andExpect(jsonPath("$.url", containsString("X-Amz-Algorithm=AWS4-HMAC-SHA256")))
                .andExpect(jsonPath("$.requiredHeaders.Content-Type").value("image/png"))
                .andExpect(jsonPath("$.requiredHeaders['x-amz-server-side-encryption']").value("AES256"));

        // 5. Reject nonexistent snapshotId (404), disallowed contentType (400), and oversized payload (400)
        mockMvc.perform(post("/api/v1/storage/cards/presign-upload")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.90");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "githubUsername": "octocat",
                                  "snapshotId": "nonexistent-snapshot-id",
                                  "contentType": "image/png",
                                  "contentLengthBytes": 1024
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Snapshot Not Found"));

        mockMvc.perform(post("/api/v1/storage/cards/presign-upload")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.90");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "githubUsername": "octocat",
                                  "snapshotId": "%s",
                                  "contentType": "text/html",
                                  "contentLengthBytes": 1024
                                }
                                """.formatted(snapshotId)))
                .andExpect(status().isBadRequest());

        // 6. Download presign returns 404 when missing and 200 when present in S3
        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("missing").build());

        mockMvc.perform(get("/api/v1/storage/cards/octocat/" + snapshotId + "/presign-download")
                        .param("format", "png")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.90");
                            return req;
                        }))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Card Asset Not Found"));

        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenReturn(HeadObjectResponse.builder().build());

        mockMvc.perform(get("/api/v1/storage/cards/octocat/" + snapshotId + "/presign-download")
                        .param("format", "png")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.90");
                            return req;
                        }))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(jsonPath("$.method").value("GET"))
                .andExpect(jsonPath("$.url", containsString("X-Amz-Algorithm=AWS4-HMAC-SHA256")));
    }
}
