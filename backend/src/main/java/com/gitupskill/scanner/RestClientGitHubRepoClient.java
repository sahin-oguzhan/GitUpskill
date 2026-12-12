package com.gitupskill.scanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.gitupskill.common.validation.GitHubUsername;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Bounded, timeout-hardened outbound GitHub REST API client.
 */
@Component
public class RestClientGitHubRepoClient implements GitHubRepoClient {

    private static final Logger log = LoggerFactory.getLogger(RestClientGitHubRepoClient.class);
    private static final Pattern SAFE_REPO_NAME = Pattern.compile("^[A-Za-z0-9._-]{1,100}$");
    private static final String GITHUB_ACCEPT = "application/vnd.github+json";

    private static final long DEFAULT_SECONDARY_RETRY_SECONDS = 60L;
    private static final long DEFAULT_SECONDARY_BACKOFF_MS = 1500L;
    private static final long MAX_SECONDARY_BACKOFF_MS = 2500L;

    private final ScannerProperties properties;
    private final RestClient restClient;

    public RestClientGitHubRepoClient(ScannerProperties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(12));
        this.restClient = restClientBuilder.requestFactory(requestFactory).build();
    }

    @Override
    public ScanSeed fetchScanSeed(GitHubUsername username, String optionalBearerToken, int maxRepos) {
        int clampedLimit = Math.max(1, Math.min(maxRepos, 100));
        int publicRepos = 0;
        int followers = 0;
        int accountAgeYears = 0;
        boolean userProfileLoaded = false;

        try {
            var userUri = UriComponentsBuilder.fromUriString(properties.getGithubApiBaseUri())
                    .pathSegment("users", username.value())
                    .build()
                    .toUri();
            JsonNode userNode = buildGetRequest(userUri, optionalBearerToken)
                    .retrieve()
                    .body(JsonNode.class);
            if (userNode != null && userNode.isObject()) {
                userProfileLoaded = true;
                publicRepos = Math.max(0, userNode.path("public_repos").asInt(0));
                followers = Math.max(0, userNode.path("followers").asInt(0));
                Instant createdAt = parseInstantOrNull(userNode.path("created_at").asText(""));
                if (createdAt != null) {
                    long days = Math.max(0, ChronoUnit.DAYS.between(createdAt, Instant.now()));
                    accountAgeYears = (int) (days / 365L);
                }
            }
        } catch (HttpClientErrorException ex) {
            int status = ex.getStatusCode().value();
            if (status == 404 || status == 403 || status == 429) {
                throw translateClientError(ex, username.value());
            }
        } catch (Exception ignored) {
            // Fall back to repository listing even if profile metrics endpoint timed out
        }

        if (userProfileLoaded && publicRepos == 0) {
            return new ScanSeed(
                    new GitHubAccountMetrics(0, 0, 0L, 0L, followers, accountAgeYears),
                    List.of());
        }

        boolean hasToken = (optionalBearerToken != null && !optionalBearerToken.isBlank())
                || (properties.getServerFallbackToken() != null && !properties.getServerFallbackToken().isBlank());
        int maxPages = hasToken ? 15 : 2;

        int originalCount = 0;
        long totalStars = 0;
        long totalForks = 0;
        Map<String, GitHubRepoSummary> byName = new LinkedHashMap<>();

        var firstPageUri = buildOwnerReposPageUri(username, 1);
        JsonNode firstPageRoot;
        try {
            firstPageRoot = buildGetRequest(firstPageUri, optionalBearerToken)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (HttpClientErrorException ex) {
            throw translateClientError(ex, username.value());
        } catch (Exception ex) {
            throw new GitHubScanException("Failed to fetch public repositories from GitHub.", ex);
        }

        if (firstPageRoot == null || !firstPageRoot.isArray()) {
            return new ScanSeed(
                    new GitHubAccountMetrics(publicRepos, 0, 0L, 0L, followers, accountAgeYears),
                    List.of());
        }

        int firstPageCount = 0;
        for (JsonNode item : firstPageRoot) {
            firstPageCount++;
            boolean fork = item.path("fork").asBoolean(false);
            boolean archived = item.path("archived").asBoolean(false);
            if (!fork && !archived) {
                originalCount++;
                totalStars += Math.max(0L, item.path("stargazers_count").asLong(0L));
                totalForks += Math.max(0L, item.path("forks_count").asLong(0L));
            }
            parseRepoSummary(item).ifPresent(repo -> byName.putIfAbsent(repo.name().toLowerCase(Locale.ROOT), repo));
        }

        if (firstPageCount >= 100) {
            fetchTopStarredRepositories(username, optionalBearerToken, Math.min(clampedLimit, 30))
                    .forEach(repo -> byName.putIfAbsent(repo.name().toLowerCase(Locale.ROOT), repo));

            for (int page = 2; page <= maxPages; page++) {
                try {
                    JsonNode pageRoot = buildGetRequest(buildOwnerReposPageUri(username, page), optionalBearerToken)
                            .retrieve()
                            .body(JsonNode.class);
                    if (pageRoot == null || !pageRoot.isArray() || pageRoot.isEmpty()) {
                        break;
                    }
                    for (JsonNode item : pageRoot) {
                        boolean fork = item.path("fork").asBoolean(false);
                        boolean archived = item.path("archived").asBoolean(false);
                        if (!fork && !archived) {
                            originalCount++;
                            totalStars += Math.max(0L, item.path("stargazers_count").asLong(0L));
                            totalForks += Math.max(0L, item.path("forks_count").asLong(0L));
                        }
                    }
                    if (pageRoot.size() < 100) {
                        break;
                    }
                } catch (Exception ex) {
                    break;
                }
            }
        }

        GitHubAccountMetrics metrics = new GitHubAccountMetrics(
                publicRepos,
                originalCount,
                totalStars,
                totalForks,
                followers,
                accountAgeYears);
        List<GitHubRepoSummary> selectedRepos = selectBalancedRepositories(List.copyOf(byName.values()), clampedLimit);
        return new ScanSeed(metrics, selectedRepos);
    }

    private java.net.URI buildOwnerReposPageUri(GitHubUsername username, int page) {
        return UriComponentsBuilder.fromUriString(properties.getGithubApiBaseUri())
                .pathSegment("users", username.value(), "repos")
                .queryParam("type", "owner")
                .queryParam("sort", "pushed")
                .queryParam("per_page", 100)
                .queryParam("page", page)
                .build()
                .toUri();
    }

    @Override
    public GitHubAccountMetrics fetchAccountMetrics(GitHubUsername username, String optionalBearerToken) {
        int publicRepos = 0;
        int followers = 0;
        int accountAgeYears = 0;

        try {
            var userUri = UriComponentsBuilder.fromUriString(properties.getGithubApiBaseUri())
                    .pathSegment("users", username.value())
                    .build()
                    .toUri();
            JsonNode userNode = buildGetRequest(userUri, optionalBearerToken)
                    .retrieve()
                    .body(JsonNode.class);
            if (userNode != null && userNode.isObject()) {
                publicRepos = Math.max(0, userNode.path("public_repos").asInt(0));
                followers = Math.max(0, userNode.path("followers").asInt(0));
                Instant createdAt = parseInstantOrNull(userNode.path("created_at").asText(""));
                if (createdAt != null) {
                    long days = Math.max(0, ChronoUnit.DAYS.between(createdAt, Instant.now()));
                    accountAgeYears = (int) (days / 365L);
                }
            }
        } catch (Exception ex) {
            return GitHubAccountMetrics.EMPTY;
        }

        boolean hasToken = (optionalBearerToken != null && !optionalBearerToken.isBlank())
                || (properties.getServerFallbackToken() != null && !properties.getServerFallbackToken().isBlank());
        int maxPages = hasToken ? 15 : 2;

        int originalCount = 0;
        long totalStars = 0;
        long totalForks = 0;

        for (int page = 1; page <= maxPages; page++) {
            try {
                var pageUri = UriComponentsBuilder.fromUriString(properties.getGithubApiBaseUri())
                        .pathSegment("users", username.value(), "repos")
                        .queryParam("type", "owner")
                        .queryParam("sort", "pushed")
                        .queryParam("per_page", 100)
                        .queryParam("page", page)
                        .build()
                        .toUri();
                JsonNode root = buildGetRequest(pageUri, optionalBearerToken)
                        .retrieve()
                        .body(JsonNode.class);
                if (root == null || !root.isArray() || root.isEmpty()) {
                    break;
                }
                for (JsonNode item : root) {
                    boolean fork = item.path("fork").asBoolean(false);
                    boolean archived = item.path("archived").asBoolean(false);
                    if (!fork && !archived) {
                        originalCount++;
                        totalStars += Math.max(0L, item.path("stargazers_count").asLong(0L));
                        totalForks += Math.max(0L, item.path("forks_count").asLong(0L));
                    }
                }
                if (root.size() < 100) {
                    break;
                }
            } catch (Exception ex) {
                break;
            }
        }

        return new GitHubAccountMetrics(
                publicRepos,
                originalCount,
                totalStars,
                totalForks,
                followers,
                accountAgeYears);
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
                .queryParam("sort", "pushed")
                .queryParam("per_page", 100)
                .build()
                .toUri();

        try {
            JsonNode root = buildGetRequest(uri, optionalBearerToken)
                    .retrieve()
                    .body(JsonNode.class);

            if (root == null || !root.isArray()) {
                return List.of();
            }

            Map<String, GitHubRepoSummary> byName = new LinkedHashMap<>();
            int rawCount = 0;
            for (JsonNode item : root) {
                rawCount++;
                parseRepoSummary(item).ifPresent(repo -> byName.putIfAbsent(repo.name().toLowerCase(Locale.ROOT), repo));
            }

            // For prolific users (>100 repos), also fetch their top-starred original repositories
            if (rawCount >= 100) {
                fetchTopStarredRepositories(username, optionalBearerToken, Math.min(clampedLimit, 30))
                        .forEach(repo -> byName.putIfAbsent(repo.name().toLowerCase(Locale.ROOT), repo));
            }

            return selectBalancedRepositories(List.copyOf(byName.values()), clampedLimit);
        } catch (HttpClientErrorException ex) {
            throw translateClientError(ex, username.value());
        } catch (Exception ex) {
            throw new GitHubScanException("Failed to fetch public repositories from GitHub.", ex);
        }
    }

    private Optional<GitHubRepoSummary> parseRepoSummary(JsonNode item) {
        String name = item.path("name").asText("");
        String defaultBranch = item.path("default_branch").asText("main");
        boolean fork = item.path("fork").asBoolean(false);
        boolean archived = item.path("archived").asBoolean(false);
        Instant pushedAt = parseInstantOrNull(item.path("pushed_at").asText(""));
        int stars = Math.max(0, item.path("stargazers_count").asInt(0));
        if (!archived && SAFE_REPO_NAME.matcher(name).matches()) {
            return Optional.of(new GitHubRepoSummary(name, defaultBranch, fork, false, pushedAt, stars));
        }
        return Optional.empty();
    }

    private List<GitHubRepoSummary> fetchTopStarredRepositories(
            GitHubUsername username,
            String optionalBearerToken,
            int limit) {
        try {
            var searchUri = UriComponentsBuilder.fromUriString(properties.getGithubApiBaseUri())
                    .pathSegment("search", "repositories")
                    .queryParam("q", "user:" + username.value() + " fork:false")
                    .queryParam("sort", "stars")
                    .queryParam("order", "desc")
                    .queryParam("per_page", limit)
                    .build()
                    .toUri();
            JsonNode root = buildGetRequest(searchUri, optionalBearerToken)
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null || !root.path("items").isArray()) {
                return List.of();
            }
            List<GitHubRepoSummary> starred = new ArrayList<>();
            for (JsonNode item : root.path("items")) {
                parseRepoSummary(item).ifPresent(starred::add);
            }
            return starred;
        } catch (Exception ex) {
            // Search API has tighter rate limits; fall back gracefully to the primary repo list
            return List.of();
        }
    }

    static List<GitHubRepoSummary> selectBalancedRepositories(List<GitHubRepoSummary> allRepos, int limit) {
        if (allRepos.size() <= limit) {
            return allRepos;
        }

        // Blend top-starred original repositories (60%) with most-recently-pushed repositories (40%)
        // so both flagship open-source impact and recent engineering activity are represented.
        int starredQuota = (int) Math.ceil(limit * 0.6);
        Map<String, GitHubRepoSummary> selected = new LinkedHashMap<>();

        allRepos.stream()
                .filter(r -> !r.fork() && r.stargazersCount() > 0)
                .sorted(Comparator.comparingInt(GitHubRepoSummary::stargazersCount).reversed()
                        .thenComparing(GitHubRepoSummary::pushedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(starredQuota)
                .forEach(r -> selected.put(r.name().toLowerCase(Locale.ROOT), r));

        allRepos.stream()
                .sorted(Comparator.comparing(GitHubRepoSummary::fork)
                        .thenComparing(GitHubRepoSummary::pushedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Comparator.comparingInt(GitHubRepoSummary::stargazersCount).reversed()))
                .forEach(r -> {
                    if (selected.size() < limit) {
                        selected.putIfAbsent(r.name().toLowerCase(Locale.ROOT), r);
                    }
                });

        return List.copyOf(selected.values());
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
                .encode()
                .toUri();

        try {
            JsonNode root = fetchJsonWithSecondaryRetry(uri, optionalBearerToken, "tree:" + repoName);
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
            if (status.value() == 403 || status.value() == 429) {
                RuntimeException translated = translateClientError(ex, username.value());
                if (translated instanceof GitHubUpstreamRateLimitException rateEx && rateEx.secondaryLimit()) {
                    log.warn("Skipping repository tree repo={} due to secondary GitHub rate limit status={} remaining={}",
                            repoName, rateEx.statusCode(), rateEx.remaining());
                    return List.of();
                }
                throw translated;
            }
            // Empty repository (409), missing branch (404), or unavailable repo -> safely skip
            log.warn("Skipping repository tree repo={} status={}", repoName, status.value());
            return List.of();
        } catch (Exception ex) {
            // Single-repository timeout or transient error should not abort the entire profile scan
            log.warn("Skipping repository tree repo={} errorClass={}", repoName, ex.getClass().getSimpleName());
            return List.of();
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
            JsonNode root = fetchJsonWithSecondaryRetry(
                    builder.build().encode().toUri(),
                    optionalBearerToken,
                    "content:" + repoName + "/" + filePath);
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
            int status = ex.getStatusCode().value();
            if (status == 403 || status == 429) {
                RuntimeException translated = translateClientError(ex, username.value());
                if (translated instanceof GitHubUpstreamRateLimitException rateEx && rateEx.secondaryLimit()) {
                    log.warn("Skipping file content repo={} path={} due to secondary GitHub rate limit status={} remaining={}",
                            repoName, filePath, rateEx.statusCode(), rateEx.remaining());
                    return Optional.empty();
                }
                throw translated;
            }
            if (status != 404) {
                log.warn("Skipping file content repo={} path={} status={}", repoName, filePath, status);
            }
            return Optional.empty();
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

    private JsonNode fetchJsonWithSecondaryRetry(
            java.net.URI uri,
            String optionalBearerToken,
            String context) {
        try {
            return buildGetRequest(uri, optionalBearerToken)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (HttpClientErrorException ex) {
            if (!isSecondaryRateLimitResponse(ex)) {
                throw ex;
            }
            long backoffMs = computeSecondaryBackoffMs(ex.getResponseHeaders());
            log.warn("Retrying GitHub request context={} after secondary rate limit status={} backoffMs={}",
                    context, ex.getStatusCode().value(), backoffMs);
            try {
                Thread.sleep(backoffMs);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw ex;
            }
            return buildGetRequest(uri, optionalBearerToken)
                    .retrieve()
                    .body(JsonNode.class);
        }
    }

    private static boolean isSecondaryRateLimitResponse(HttpClientErrorException ex) {
        int status = ex.getStatusCode().value();
        if (status != 403 && status != 429) {
            return false;
        }
        HttpHeaders headers = ex.getResponseHeaders();
        String remaining = headers != null ? headers.getFirst("X-RateLimit-Remaining") : null;
        if ("0".equals(remaining)) {
            return false;
        }
        String retryAfterHeader = headers != null ? headers.getFirst(HttpHeaders.RETRY_AFTER) : null;
        String bodyLower = ex.getResponseBodyAsString().toLowerCase(Locale.ROOT);
        return status == 429 || retryAfterHeader != null || bodyLower.contains("rate limit");
    }

    private static long computeSecondaryBackoffMs(HttpHeaders headers) {
        String retryAfterHeader = headers != null ? headers.getFirst(HttpHeaders.RETRY_AFTER) : null;
        if (retryAfterHeader != null && !retryAfterHeader.isBlank()) {
            try {
                long seconds = Long.parseLong(retryAfterHeader.trim());
                if (seconds > 0) {
                    return Math.min(seconds * 1000L, MAX_SECONDARY_BACKOFF_MS);
                }
            } catch (NumberFormatException ignored) {
                // Fall back to default backoff
            }
        }
        return DEFAULT_SECONDARY_BACKOFF_MS;
    }

    RuntimeException translateClientError(HttpClientErrorException ex, String username) {
        int status = ex.getStatusCode().value();
        if (status == 404) {
            return new GitHubUserNotFoundException(username);
        }
        if (status == 403 || status == 429) {
            HttpHeaders headers = ex.getResponseHeaders();
            String remaining = headers != null ? headers.getFirst("X-RateLimit-Remaining") : null;
            String retryAfterHeader = headers != null ? headers.getFirst(HttpHeaders.RETRY_AFTER) : null;
            String resetHeader = headers != null ? headers.getFirst("X-RateLimit-Reset") : null;
            String bodyLower = ex.getResponseBodyAsString().toLowerCase(Locale.ROOT);

            boolean isPrimaryExhausted = "0".equals(remaining);
            boolean isRateLimit = status == 429
                    || isPrimaryExhausted
                    || retryAfterHeader != null
                    || bodyLower.contains("rate limit");
            if (!isRateLimit) {
                return new GitHubScanException("GitHub API rejected request with status " + status, ex);
            }

            boolean secondaryLimit = !isPrimaryExhausted;
            Long retryAfterSeconds = resolveRetryAfterSeconds(retryAfterHeader, resetHeader, secondaryLimit);
            return new GitHubUpstreamRateLimitException(
                    "GitHub API rate limit reached.",
                    status,
                    retryAfterSeconds,
                    remaining,
                    secondaryLimit,
                    username);
        }
        return new GitHubScanException("GitHub API rejected request with status " + status, ex);
    }

    private static Long resolveRetryAfterSeconds(
            String retryAfterHeader,
            String resetHeader,
            boolean secondaryLimit) {
        if (retryAfterHeader != null && !retryAfterHeader.isBlank()) {
            try {
                long parsed = Long.parseLong(retryAfterHeader.trim());
                if (parsed > 0) {
                    return Math.min(parsed, 3600L);
                }
            } catch (NumberFormatException ignored) {
                // Ignore non-numeric Retry-After date format
            }
        }
        if (secondaryLimit) {
            // Secondary rate limits are temporary burst caps; do not report the hourly X-RateLimit-Reset window
            return DEFAULT_SECONDARY_RETRY_SECONDS;
        }
        if (resetHeader != null && !resetHeader.isBlank()) {
            try {
                long resetEpoch = Long.parseLong(resetHeader.trim());
                long delta = resetEpoch - Instant.now().getEpochSecond();
                if (delta > 0) {
                    return Math.min(delta, 3600L);
                }
            } catch (NumberFormatException ignored) {
                // Ignore invalid reset epoch
            }
        }
        return null;
    }
}
