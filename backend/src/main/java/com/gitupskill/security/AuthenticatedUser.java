package com.gitupskill.security;

import java.time.Instant;

/**
 * Verified authenticated caller principal produced by optional GitHub OAuth.
 */
public record AuthenticatedUser(
        String subject,
        String githubUsername,
        String avatarUrl,
        String tokenId,
        Instant expiresAt) {
}
