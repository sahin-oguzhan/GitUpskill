package com.gitupskill.security.oauth;

import com.gitupskill.security.JwtTokenService;
import com.gitupskill.security.SecurityProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * Orchestrates optional GitHub OAuth login with cryptographic CSRF state cookies,
 * constant-time state verification, and allowlisted redirect targets.
 */
@Service
public class GitHubOAuthService {

    private static final Pattern SAFE_OAUTH_CODE = Pattern.compile("^[A-Za-z0-9_-]{8,128}$");
    private static final Pattern SAFE_OAUTH_STATE = Pattern.compile("^[A-Za-z0-9_-]{32,128}$");

    private final SecurityProperties properties;
    private final GitHubOAuthClient oauthClient;
    private final JwtTokenService jwtTokenService;
    private final GitHubOAuthSessionStore sessionStore;
    private final SecureRandom secureRandom = new SecureRandom();

    public GitHubOAuthService(
            SecurityProperties properties,
            GitHubOAuthClient oauthClient,
            JwtTokenService jwtTokenService,
            GitHubOAuthSessionStore sessionStore) {
        this.properties = properties;
        this.oauthClient = oauthClient;
        this.jwtTokenService = jwtTokenService;
        this.sessionStore = sessionStore;
    }

    public boolean isEnabled() {
        return properties.getGithubOauth().isConfiguredAndEnabled();
    }

    public OAuthLoginStart startLogin() {
        var oauth = properties.getGithubOauth();
        byte[] stateBytes = new byte[32];
        secureRandom.nextBytes(stateBytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(stateBytes);

        String authorizeUrl = UriComponentsBuilder.fromUriString(oauth.getAuthorizeUri())
                .queryParam("client_id", oauth.getClientId())
                .queryParam("redirect_uri", oauth.getRedirectUri())
                .queryParam("scope", "read:user")
                .queryParam("state", state)
                .build()
                .encode()
                .toUriString();

        ResponseCookie stateCookie = ResponseCookie.from(oauth.getStateCookieName(), state)
                .httpOnly(true)
                .secure(properties.isCookieSecure())
                .sameSite("Lax")
                .path("/api/v1/auth/github/callback")
                .maxAge(oauth.getStateTtlSeconds())
                .build();

        return new OAuthLoginStart(authorizeUrl, stateCookie);
    }

    public OAuthCallbackResult completeCallback(String code, String stateParam, String stateCookie) {
        if (code == null || !SAFE_OAUTH_CODE.matcher(code).matches()) {
            throw new IllegalArgumentException("Invalid OAuth authorization code.");
        }
        if (stateParam == null || stateCookie == null
                || !SAFE_OAUTH_STATE.matcher(stateParam).matches()
                || !SAFE_OAUTH_STATE.matcher(stateCookie).matches()
                || !MessageDigest.isEqual(
                        stateParam.getBytes(StandardCharsets.UTF_8),
                        stateCookie.getBytes(StandardCharsets.UTF_8))) {
            throw new InvalidOAuthStateException("OAuth state verification failed.");
        }

        var oauth = properties.getGithubOauth();
        String githubAccessToken = oauthClient.exchangeCodeForAccessToken(code, oauth.getRedirectUri());
        GitHubOAuthClient.GitHubUserProfile profile = oauthClient.fetchUserProfile(githubAccessToken);

        JwtTokenService.IssuedToken issued = jwtTokenService.issueToken(
                String.valueOf(profile.id()),
                profile.username(),
                profile.avatarUrl());

        sessionStore.store(issued.tokenId(), githubAccessToken);

        ResponseCookie sessionCookie = ResponseCookie.from(properties.getJwt().getCookieName(), issued.token())
                .httpOnly(true)
                .secure(properties.isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(properties.getJwt().getTtlSeconds())
                .build();

        ResponseCookie clearStateCookie = buildClearStateCookie();

        String redirectTarget = UriComponentsBuilder.fromUriString(oauth.getFrontendRedirectUri())
                .queryParam("auth", "connected")
                .build()
                .toUriString();

        return new OAuthCallbackResult(redirectTarget, sessionCookie, clearStateCookie);
    }

    public ResponseCookie buildClearStateCookie() {
        return ResponseCookie.from(properties.getGithubOauth().getStateCookieName(), "")
                .httpOnly(true)
                .secure(properties.isCookieSecure())
                .sameSite("Lax")
                .path("/api/v1/auth/github/callback")
                .maxAge(0)
                .build();
    }

    public ResponseCookie buildClearSessionCookie() {
        return ResponseCookie.from(properties.getJwt().getCookieName(), "")
                .httpOnly(true)
                .secure(properties.isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
    }

    public record OAuthLoginStart(String authorizeUrl, ResponseCookie stateCookie) {
    }

    public record OAuthCallbackResult(
            String redirectTarget,
            ResponseCookie sessionCookie,
            ResponseCookie clearStateCookie) {
    }

    public static final class InvalidOAuthStateException extends RuntimeException {
        public InvalidOAuthStateException(String message) {
            super(message);
        }
    }
}
