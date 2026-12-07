package com.gitupskill.security.oauth;

import com.gitupskill.common.validation.GitHubUsername;

public interface GitHubOAuthClient {

    String exchangeCodeForAccessToken(String code, String redirectUri);

    GitHubUserProfile fetchUserProfile(String accessToken);

    record GitHubUserProfile(long id, GitHubUsername username, String avatarUrl) {
    }

    final class GitHubOAuthException extends RuntimeException {
        public GitHubOAuthException(String message) {
            super(message);
        }

        public GitHubOAuthException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
