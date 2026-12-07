package com.gitupskill.security.oauth;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.gitupskill.security.SecurityProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * Server-side bounded storage for optional GitHub OAuth API tokens keyed by session jti.
 * Raw upstream GitHub tokens are never exposed in cookies, JWT payloads, responses, or logs.
 */
@Component
public class GitHubOAuthSessionStore {

    private final Cache<String, String> githubAccessTokens;

    public GitHubOAuthSessionStore(SecurityProperties properties) {
        long ttl = Math.max(properties.getJwt().getTtlSeconds(), 300);
        this.githubAccessTokens = Caffeine.newBuilder()
                .maximumSize(50_000)
                .expireAfterWrite(Duration.ofSeconds(ttl))
                .build();
    }

    public void store(String tokenId, String githubAccessToken) {
        if (tokenId != null && !tokenId.isBlank() && githubAccessToken != null && !githubAccessToken.isBlank()) {
            githubAccessTokens.put(tokenId, githubAccessToken);
        }
    }

    public Optional<String> find(String tokenId) {
        if (tokenId == null || tokenId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(githubAccessTokens.getIfPresent(tokenId));
    }

    public void remove(String tokenId) {
        if (tokenId != null && !tokenId.isBlank()) {
            githubAccessTokens.invalidate(tokenId);
        }
    }
}
