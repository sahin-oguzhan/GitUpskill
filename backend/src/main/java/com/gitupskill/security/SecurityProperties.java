package com.gitupskill.security;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "app.security")
public class SecurityProperties {

    private long maxRequestBodyBytes = 65_536;
    private boolean cookieSecure = false;
    private boolean hstsEnabled = false;
    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private RateLimit rateLimit = new RateLimit();
    private GitHubOAuth githubOauth = new GitHubOAuth();

    @PostConstruct
    void validateStartupConfiguration() {
        if (jwt.secret == null || jwt.secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "app.security.jwt.secret must be configured with at least 32 UTF-8 bytes.");
        }
        if (jwt.ttlSeconds <= 0) {
            throw new IllegalStateException("app.security.jwt.ttl-seconds must be positive.");
        }
        if (maxRequestBodyBytes <= 0) {
            throw new IllegalStateException("app.security.max-request-body-bytes must be positive.");
        }
        if (rateLimit.anonymousCapacity <= 0
                || rateLimit.authenticatedCapacity <= 0
                || rateLimit.targetUsernameCapacity <= 0) {
            throw new IllegalStateException("Rate limit capacities must be positive.");
        }
    }

    public long getMaxRequestBodyBytes() {
        return maxRequestBodyBytes;
    }

    public void setMaxRequestBodyBytes(long maxRequestBodyBytes) {
        this.maxRequestBodyBytes = maxRequestBodyBytes;
    }

    public boolean isCookieSecure() {
        return cookieSecure;
    }

    public void setCookieSecure(boolean cookieSecure) {
        this.cookieSecure = cookieSecure;
    }

    public boolean isHstsEnabled() {
        return hstsEnabled;
    }

    public void setHstsEnabled(boolean hstsEnabled) {
        this.hstsEnabled = hstsEnabled;
    }

    public Cors getCors() {
        return cors;
    }

    public void setCors(Cors cors) {
        this.cors = cors;
    }

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(RateLimit rateLimit) {
        this.rateLimit = rateLimit;
    }

    public GitHubOAuth getGithubOauth() {
        return githubOauth;
    }

    public void setGithubOauth(GitHubOAuth githubOauth) {
        this.githubOauth = githubOauth;
    }

    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:3000"));

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class Jwt {
        private String secret = "";
        private String issuer = "gitupskill-auth";
        private String audience = "gitupskill-api";
        private long ttlSeconds = 3600;
        private String cookieName = "gitupskill_session";

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }

        public String getAudience() {
            return audience;
        }

        public void setAudience(String audience) {
            this.audience = audience;
        }

        public long getTtlSeconds() {
            return ttlSeconds;
        }

        public void setTtlSeconds(long ttlSeconds) {
            this.ttlSeconds = ttlSeconds;
        }

        public String getCookieName() {
            return cookieName;
        }

        public void setCookieName(String cookieName) {
            this.cookieName = cookieName;
        }
    }

    public static class RateLimit {
        private boolean enabled = true;
        private boolean failClosed = false;
        private List<String> trustedProxies = new ArrayList<>(List.of("127.0.0.1", "::1"));
        private int anonymousCapacity = 30;
        private int anonymousRefillPerMinute = 30;
        private int authenticatedCapacity = 120;
        private int authenticatedRefillPerMinute = 120;
        private int targetUsernameCapacity = 10;
        private int targetUsernameRefillPerMinute = 10;
        private long maxBuckets = 50_000;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isFailClosed() {
            return failClosed;
        }

        public void setFailClosed(boolean failClosed) {
            this.failClosed = failClosed;
        }

        public List<String> getTrustedProxies() {
            return trustedProxies;
        }

        public void setTrustedProxies(List<String> trustedProxies) {
            this.trustedProxies = trustedProxies;
        }

        public int getAnonymousCapacity() {
            return anonymousCapacity;
        }

        public void setAnonymousCapacity(int anonymousCapacity) {
            this.anonymousCapacity = anonymousCapacity;
        }

        public int getAnonymousRefillPerMinute() {
            return anonymousRefillPerMinute;
        }

        public void setAnonymousRefillPerMinute(int anonymousRefillPerMinute) {
            this.anonymousRefillPerMinute = anonymousRefillPerMinute;
        }

        public int getAuthenticatedCapacity() {
            return authenticatedCapacity;
        }

        public void setAuthenticatedCapacity(int authenticatedCapacity) {
            this.authenticatedCapacity = authenticatedCapacity;
        }

        public int getAuthenticatedRefillPerMinute() {
            return authenticatedRefillPerMinute;
        }

        public void setAuthenticatedRefillPerMinute(int authenticatedRefillPerMinute) {
            this.authenticatedRefillPerMinute = authenticatedRefillPerMinute;
        }

        public int getTargetUsernameCapacity() {
            return targetUsernameCapacity;
        }

        public void setTargetUsernameCapacity(int targetUsernameCapacity) {
            this.targetUsernameCapacity = targetUsernameCapacity;
        }

        public int getTargetUsernameRefillPerMinute() {
            return targetUsernameRefillPerMinute;
        }

        public void setTargetUsernameRefillPerMinute(int targetUsernameRefillPerMinute) {
            this.targetUsernameRefillPerMinute = targetUsernameRefillPerMinute;
        }

        public long getMaxBuckets() {
            return maxBuckets;
        }

        public void setMaxBuckets(long maxBuckets) {
            this.maxBuckets = maxBuckets;
        }
    }

    public static class GitHubOAuth {
        private boolean enabled = false;
        private String clientId = "";
        private String clientSecret = "";
        private String redirectUri = "http://localhost:8080/api/v1/auth/github/callback";
        private String frontendRedirectUri = "http://localhost:3000";
        private String authorizeUri = "https://github.com/login/oauth/authorize";
        private String tokenUri = "https://github.com/login/oauth/access_token";
        private String userApiUri = "https://api.github.com/user";
        private String stateCookieName = "gitupskill_oauth_state";
        private long stateTtlSeconds = 300;

        public boolean isConfiguredAndEnabled() {
            return enabled
                    && clientId != null && !clientId.isBlank()
                    && clientSecret != null && !clientSecret.isBlank();
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }

        public String getClientSecret() {
            return clientSecret;
        }

        public void setClientSecret(String clientSecret) {
            this.clientSecret = clientSecret;
        }

        public String getRedirectUri() {
            return redirectUri;
        }

        public void setRedirectUri(String redirectUri) {
            this.redirectUri = redirectUri;
        }

        public String getFrontendRedirectUri() {
            return frontendRedirectUri;
        }

        public void setFrontendRedirectUri(String frontendRedirectUri) {
            this.frontendRedirectUri = frontendRedirectUri;
        }

        public String getAuthorizeUri() {
            return authorizeUri;
        }

        public void setAuthorizeUri(String authorizeUri) {
            this.authorizeUri = authorizeUri;
        }

        public String getTokenUri() {
            return tokenUri;
        }

        public void setTokenUri(String tokenUri) {
            this.tokenUri = tokenUri;
        }

        public String getUserApiUri() {
            return userApiUri;
        }

        public void setUserApiUri(String userApiUri) {
            this.userApiUri = userApiUri;
        }

        public String getStateCookieName() {
            return stateCookieName;
        }

        public void setStateCookieName(String stateCookieName) {
            this.stateCookieName = stateCookieName;
        }

        public long getStateTtlSeconds() {
            return stateTtlSeconds;
        }

        public void setStateTtlSeconds(long stateTtlSeconds) {
            this.stateTtlSeconds = stateTtlSeconds;
        }
    }
}
