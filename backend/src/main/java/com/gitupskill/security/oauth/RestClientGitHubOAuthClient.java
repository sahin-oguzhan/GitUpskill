package com.gitupskill.security.oauth;

import com.fasterxml.jackson.databind.JsonNode;
import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.security.SecurityProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;
import java.util.Set;

/**
 * Outbound GitHub OAuth HTTP client with bounded connect/read timeouts,
 * strict server-configured endpoints (no caller-controlled URLs), and upstream JSON validation.
 */
@Component
public class RestClientGitHubOAuthClient implements GitHubOAuthClient {

    private static final Set<String> ALLOWED_AVATAR_HOSTS = Set.of(
            "avatars.githubusercontent.com",
            "github.com");

    private final SecurityProperties properties;
    private final RestClient restClient;

    public RestClientGitHubOAuthClient(SecurityProperties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = restClientBuilder.requestFactory(requestFactory).build();
    }

    @Override
    public String exchangeCodeForAccessToken(String code, String redirectUri) {
        var oauth = properties.getGithubOauth();
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", oauth.getClientId());
        form.add("client_secret", oauth.getClientSecret());
        form.add("code", code);
        form.add("redirect_uri", redirectUri);

        try {
            JsonNode response = restClient.post()
                    .uri(oauth.getTokenUri())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || !response.isObject()) {
                throw new GitHubOAuthException("GitHub token exchange returned an empty response.");
            }
            JsonNode tokenNode = response.get("access_token");
            if (tokenNode == null || !tokenNode.isTextual() || tokenNode.asText().isBlank()) {
                throw new GitHubOAuthException("GitHub token exchange did not return an access token.");
            }
            return tokenNode.asText();
        } catch (GitHubOAuthException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new GitHubOAuthException("GitHub token exchange failed.", ex);
        }
    }

    @Override
    public GitHubUserProfile fetchUserProfile(String accessToken) {
        var oauth = properties.getGithubOauth();
        try {
            JsonNode response = restClient.get()
                    .uri(oauth.getUserApiUri())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .header(HttpHeaders.USER_AGENT, "GitUpskill-OAuth-Client")
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || !response.isObject()) {
                throw new GitHubOAuthException("GitHub user profile response was empty.");
            }
            JsonNode idNode = response.get("id");
            JsonNode loginNode = response.get("login");
            if (idNode == null || !idNode.isIntegralNumber() || idNode.longValue() <= 0
                    || loginNode == null || !loginNode.isTextual()) {
                throw new GitHubOAuthException("GitHub user profile missing required fields.");
            }

            GitHubUsername username = GitHubUsername.parse(loginNode.asText());
            String avatarUrl = sanitizeAvatarUrl(response.get("avatar_url"));
            return new GitHubUserProfile(idNode.longValue(), username, avatarUrl);
        } catch (GitHubOAuthException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new GitHubOAuthException("Failed to fetch GitHub user profile.", ex);
        }
    }

    static String sanitizeAvatarUrl(JsonNode avatarNode) {
        if (avatarNode == null || !avatarNode.isTextual() || avatarNode.asText().isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(avatarNode.asText().trim());
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                return null;
            }
            String host = uri.getHost();
            if (host == null || !ALLOWED_AVATAR_HOSTS.contains(host.toLowerCase())) {
                return null;
            }
            return uri.toString();
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
