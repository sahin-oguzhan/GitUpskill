package com.gitupskill.scanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.gitupskill.common.validation.GitHubUsername;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Bounded, timeout-hardened outbound GitHub REST API client.
 */
@Component
public class RestClientGitHubRepoClient implements GitHubRepoClient {

    private static final Pattern SAFE_REPO_NAME = Pattern.compile("^[A-Za-z0-9._-]{1,100}$");
    private static final String GITHUB_ACCEPT = "application/vnd.github+json";

    private final ScannerProperties properties;
    private final RestClient restClient;

    public RestClientGitHubRepoClient(ScannerProperties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(8));
        this.restClient = restClientBuilder.requestFactory(requestFactory).build();
    }

    @Override
    public List<GitHubRepoSummary> listPublicRepositories(
            GitHubUsername username,
            String optionalBearerToken,
            int maxRepos) {
        int clampedLimit = Math.max(1, Math.min(maxRepos, 100));
        var uri = UriComponentsBuilder.fromUriString(properties.getGithubApiBaseUri())
                .pathSegment("users", username.value(), "repos")
                .queryParam("type", "owner")
                .queryParam("sort", "updated")
                .queryParam("per_page", clampedLimit)
                .build()
                .toUri();

        try {
            JsonNode root = buildGetRequest(uri, optionalBearerToken)
                    .retrieve()
                    .body(JsonNode.class);

            if (root == null || !root.isArray()) {
                return List.of();
            }

            List<GitHubRepoSummary> repos = new ArrayList<>();
            for (JsonNode item : root) {
                String name = item.path("name").asText("");
                String defaultBranch = item.path("default_branch").asText("main");
                boolean fork = item.path("fork").asBoolean(false);
                boolean archived = item.path("archived").asBoolean(false);
                Instant pushedAt = parseInstantOrNull(item.path("pushed_at").asText(""));
                int stars = Math.max(0, item.path("stargazers_count").asInt(0));
                if (!archived && SAFE_REPO_NAME.matcher(name).matches()) {
                    repos.add(new GitHubRepoSummary(name, defaultBranch, fork, false, pushedAt, stars));
                }
            }
            return repos;
        } catch (HttpClientErrorException ex) {
            throw translateClientError(ex, username.value());
        } catch (Exception ex) {
            throw new GitHubScanException("Failed to fetch public repositories from GitHub.", ex);
        }
    }

    @Override
    public List<RepoTreeEntry> listRepositoryFiles(
            GitHubUsername username,
            String repoName,
            String defaultBranch,
            String optionalBearerToken) {
        if (!SAFE_REPO_NAME.matcher(repoName).matches()) {
            return List.of();
        }
        String branch = (defaultBranch == null || defaultBranch.isBlank()) ? "main" : defaultBranch;
        var uri = UriComponentsBuilder.fromUriString(properties.getGithubApiBaseUri())
                .pathSegment("repos", username.value(), repoName, "git", "trees", branch)
                .queryParam("recursive", "1")
                .build()
                .toUri();

        try {
            JsonNode root = buildGetRequest(uri, optionalBearerToken)
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null || !root.path("tree").isArray()) {
                return List.of();
            }

            List<RepoTreeEntry> entries = new ArrayList<>();
            for (JsonNode node : root.path("tree")) {
                if (!"blob".equals(node.path("type").asText())) {
                    continue;
                }
                String path = node.path("path").asText("");
                long size = node.path("size").asLong(0);
                if (!path.isBlank() && !path.contains("..")) {
                    entries.add(new RepoTreeEntry(path, size));
                }
            }
            return entries;
        } catch (HttpClientErrorException ex) {
            HttpStatusCode status = ex.getStatusCode();
            if (status.value() == 404 || status.value() == 409) {
                // Empty repository or missing branch -> safely skip
                return List.of();
            }
            throw translateClientError(ex, username.value());
        } catch (Exception ex) {
            throw new GitHubScanException("Failed to fetch repository tree from GitHub.", ex);
        }
    }

    @Override
    public Optional<String> fetchFileContent(
            GitHubUsername username,
            String repoName,
            String filePath,
            String optionalBearerToken,
            int maxBytes) {
        if (!SAFE_REPO_NAME.matcher(repoName).matches() || filePath == null || filePath.isBlank() || filePath.contains("..")) {
            return Optional.empty();
        }

        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(properties.getGithubApiBaseUri())
                .pathSegment("repos", username.value(), repoName, "contents");
        for (String segment : filePath.split("/")) {
            if (!segment.isBlank()) {
                builder.pathSegment(segment);
            }
        }

        try {
            JsonNode root = buildGetRequest(builder.build().toUri(), optionalBearerToken)
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null || !root.isObject()) {
                return Optional.empty();
            }
            long size = root.path("size").asLong(0);
            if (size > maxBytes) {
                return Optional.empty();
            }
            String encoding = root.path("encoding").asText("");
            String rawContent = root.path("content").asText("");
            if (!"base64".equalsIgnoreCase(encoding) || rawContent.isBlank()) {
                return Optional.empty();
            }
            byte[] decoded = Base64.getMimeDecoder().decode(rawContent);
            if (decoded.length > maxBytes) {
                return Optional.empty();
            }
            return Optional.of(new String(decoded, StandardCharsets.UTF_8));
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode().value() == 404) {
                return Optional.empty();
            }
            throw translateClientError(ex, username.value());
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private RestClient.RequestHeadersSpec<?> buildGetRequest(java.net.URI uri, String optionalBearerToken) {
        RestClient.RequestHeadersSpec<?> spec = restClient.get()
                .uri(uri)
                .header(HttpHeaders.ACCEPT, GITHUB_ACCEPT)
                .header(HttpHeaders.USER_AGENT, "GitUpskill-RepoScanner/1.0")
                .header("X-GitHub-Api-Version", "2022-11-28");

        String effectiveToken = resolveToken(optionalBearerToken);
        if (effectiveToken != null) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, "Bearer " + effectiveToken);
        }
        return spec;
    }

    private String resolveToken(String optionalUserToken) {
        if (optionalUserToken != null && !optionalUserToken.isBlank()) {
            return optionalUserToken;
        }
        String fallback = properties.getServerFallbackToken();
        return (fallback != null && !fallback.isBlank()) ? fallback : null;
    }

    private Instant parseInstantOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(raw.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private RuntimeException translateClientError(HttpClientErrorException ex, String username) {
        int status = ex.getStatusCode().value();
        if (status == 404) {
            return new GitHubUserNotFoundException(username);
        }
        if (status == 403 || status == 429) {
            return new GitHubUpstreamRateLimitException(
                    "GitHub API rate limit reached. Try again later or connect optional GitHub OAuth.");
        }
        return new GitHubScanException("GitHub API rejected request with status " + status, ex);
    }
}
