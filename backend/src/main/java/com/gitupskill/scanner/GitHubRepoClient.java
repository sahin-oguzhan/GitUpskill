package com.gitupskill.scanner;

import com.gitupskill.common.validation.GitHubUsername;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface GitHubRepoClient {

    List<GitHubRepoSummary> listPublicRepositories(GitHubUsername username, String optionalBearerToken, int maxRepos);

    List<RepoTreeEntry> listRepositoryFiles(
            GitHubUsername username,
            String repoName,
            String defaultBranch,
            String optionalBearerToken);

    Optional<String> fetchFileContent(
            GitHubUsername username,
            String repoName,
            String filePath,
            String optionalBearerToken,
            int maxBytes);

    default GitHubAccountMetrics fetchAccountMetrics(GitHubUsername username, String optionalBearerToken) {
        return GitHubAccountMetrics.EMPTY;
    }

    default ScanSeed fetchScanSeed(GitHubUsername username, String optionalBearerToken, int maxRepos) {
        GitHubAccountMetrics metrics = fetchAccountMetrics(username, optionalBearerToken);
        List<GitHubRepoSummary> repos = listPublicRepositories(username, optionalBearerToken, maxRepos);
        return new ScanSeed(metrics, repos);
    }

    record ScanSeed(
            GitHubAccountMetrics accountMetrics,
            List<GitHubRepoSummary> repositories) {
    }

    record GitHubAccountMetrics(
            int publicReposCount,
            int originalNonForkReposCount,
            long totalStars,
            long totalForks,
            int followersCount,
            int accountAgeYears) {
        public static final GitHubAccountMetrics EMPTY = new GitHubAccountMetrics(0, 0, 0, 0, 0, 0);
    }

    record GitHubRepoSummary(
            String name,
            String defaultBranch,
            boolean fork,
            boolean archived,
            Instant pushedAt,
            int stargazersCount) {

        public GitHubRepoSummary(String name, String defaultBranch, boolean fork, boolean archived) {
            this(name, defaultBranch, fork, archived, null, 0);
        }
    }

    record RepoTreeEntry(String path, long sizeBytes) {
    }

    final class GitHubUserNotFoundException extends RuntimeException {
        public GitHubUserNotFoundException(String username) {
            super("GitHub user not found: " + username);
        }
    }

    final class GitHubUpstreamRateLimitException extends RuntimeException {
        private final String username;
        private final int statusCode;
        private final Long retryAfterSeconds;
        private final String remaining;
        private final boolean secondaryLimit;

        public GitHubUpstreamRateLimitException(String message) {
            this(message, 429, null, null, false, null);
        }

        public GitHubUpstreamRateLimitException(
                String message,
                int statusCode,
                Long retryAfterSeconds,
                String remaining,
                boolean secondaryLimit) {
            this(message, statusCode, retryAfterSeconds, remaining, secondaryLimit, null);
        }

        public GitHubUpstreamRateLimitException(
                String message,
                int statusCode,
                Long retryAfterSeconds,
                String remaining,
                boolean secondaryLimit,
                String username) {
            super(message);
            this.statusCode = statusCode;
            this.retryAfterSeconds = retryAfterSeconds;
            this.remaining = remaining;
            this.secondaryLimit = secondaryLimit;
            this.username = username;
        }

        public String username() {
            return username;
        }

        public int statusCode() {
            return statusCode;
        }

        public Long retryAfterSeconds() {
            return retryAfterSeconds;
        }

        public String remaining() {
            return remaining;
        }

        public boolean secondaryLimit() {
            return secondaryLimit;
        }
    }

    final class GitHubScanException extends RuntimeException {
        public GitHubScanException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
