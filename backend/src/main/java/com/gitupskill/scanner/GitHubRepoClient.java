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
        public GitHubUpstreamRateLimitException(String message) {
            super(message);
        }
    }

    final class GitHubScanException extends RuntimeException {
        public GitHubScanException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
