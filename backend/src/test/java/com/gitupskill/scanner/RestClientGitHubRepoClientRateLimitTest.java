package com.gitupskill.scanner;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class RestClientGitHubRepoClientRateLimitTest {

    private final RestClientGitHubRepoClient client = new RestClientGitHubRepoClient(
            new ScannerProperties(),
            RestClient.builder());

    @Test
    void treats429WithRemainingQuotaAsSecondaryRateLimitWithShortRetry() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-RateLimit-Remaining", "4979");
        headers.set("X-RateLimit-Reset", String.valueOf(Instant.now().getEpochSecond() + 3576L));
        HttpClientErrorException ex = HttpClientErrorException.create(
                HttpStatus.TOO_MANY_REQUESTS,
                "Too Many Requests",
                headers,
                "{\"message\":\"You have exceeded a secondary rate limit.\"}".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);

        RuntimeException translated = client.translateClientError(ex, "demo-user");

        assertThat(translated).isInstanceOf(GitHubRepoClient.GitHubUpstreamRateLimitException.class);
        GitHubRepoClient.GitHubUpstreamRateLimitException rateEx =
                (GitHubRepoClient.GitHubUpstreamRateLimitException) translated;
        assertThat(rateEx.secondaryLimit()).isTrue();
        assertThat(rateEx.remaining()).isEqualTo("4979");
        assertThat(rateEx.retryAfterSeconds()).isEqualTo(60L);
        assertThat(rateEx.username()).isEqualTo("demo-user");
    }

    @Test
    void usesResetHeaderWhenPrimaryQuotaIsExhausted() {
        long resetIn = 1200L;
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-RateLimit-Remaining", "0");
        headers.set("X-RateLimit-Reset", String.valueOf(Instant.now().getEpochSecond() + resetIn));
        HttpClientErrorException ex = HttpClientErrorException.create(
                HttpStatus.FORBIDDEN,
                "Forbidden",
                headers,
                "{\"message\":\"API rate limit exceeded\"}".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);

        RuntimeException translated = client.translateClientError(ex, "demo-user");

        assertThat(translated).isInstanceOf(GitHubRepoClient.GitHubUpstreamRateLimitException.class);
        GitHubRepoClient.GitHubUpstreamRateLimitException rateEx =
                (GitHubRepoClient.GitHubUpstreamRateLimitException) translated;
        assertThat(rateEx.secondaryLimit()).isFalse();
        assertThat(rateEx.remaining()).isEqualTo("0");
        assertThat(rateEx.retryAfterSeconds()).isBetween(resetIn - 5L, resetIn + 2L);
    }

    @Test
    void respectsExplicitRetryAfterHeaderForSecondaryLimit() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-RateLimit-Remaining", "4950");
        headers.set(HttpHeaders.RETRY_AFTER, "25");
        HttpClientErrorException ex = HttpClientErrorException.create(
                HttpStatus.TOO_MANY_REQUESTS,
                "Too Many Requests",
                headers,
                "{}".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);

        RuntimeException translated = client.translateClientError(ex, "demo-user");

        assertThat(translated).isInstanceOf(GitHubRepoClient.GitHubUpstreamRateLimitException.class);
        GitHubRepoClient.GitHubUpstreamRateLimitException rateEx =
                (GitHubRepoClient.GitHubUpstreamRateLimitException) translated;
        assertThat(rateEx.secondaryLimit()).isTrue();
        assertThat(rateEx.retryAfterSeconds()).isEqualTo(25L);
    }
}
