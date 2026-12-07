package com.gitupskill.security.oauth;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.security.ratelimit.RateLimitStore;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.security.github-oauth.enabled=true",
        "app.security.github-oauth.client-id=test-github-client-id",
        "app.security.github-oauth.client-secret=test-github-client-secret",
        "app.security.github-oauth.redirect-uri=http://localhost:8080/api/v1/auth/github/callback",
        "app.security.github-oauth.frontend-redirect-uri=http://localhost:3000"
})
class OptionalGitHubOAuthFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RateLimitStore rateLimitStore;

    @MockitoBean
    private GitHubOAuthClient oauthClient;

    @BeforeEach
    void resetBuckets() {
        rateLimitStore.clear();
    }

    @Test
    void completesOptionalGithubOAuthWithCsrfStateAndHttpOnlySessionCookie() throws Exception {
        // 1. Start optional GitHub login
        MvcResult loginResult = mockMvc.perform(get("/api/v1/auth/github/login")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.80");
                            return req;
                        }))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("https://github.com/login/oauth/authorize")))
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("scope=read:user")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andReturn();

        String stateCookieHeader = loginResult.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(stateCookieHeader).isNotNull();
        String stateValue = extractCookieValue(stateCookieHeader, "gitupskill_oauth_state");
        assertThat(stateValue).hasSizeGreaterThanOrEqualTo(32);

        // 2. Callback with mismatched CSRF state MUST fail with 400
        mockMvc.perform(get("/api/v1/auth/github/callback")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.80");
                            return req;
                        })
                        .param("code", "valid-oauth-code-12345")
                        .param("state", "wrong-state-value-123456789012345678901234")
                        .cookie(new Cookie("gitupskill_oauth_state", stateValue)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("OAuth Callback Rejected"));

        // 3. Callback with matching state exchanges code and issues HttpOnly JWT cookie
        when(oauthClient.exchangeCodeForAccessToken(
                eq("valid-oauth-code-12345"),
                eq("http://localhost:8080/api/v1/auth/github/callback")))
                .thenReturn("gho_secret_upstream_token_never_leaked");
        when(oauthClient.fetchUserProfile("gho_secret_upstream_token_never_leaked"))
                .thenReturn(new GitHubOAuthClient.GitHubUserProfile(
                        10042L,
                        GitHubUsername.parse("sahin-oguzhan"),
                        "https://avatars.githubusercontent.com/u/10042"));

        MvcResult callbackResult = mockMvc.perform(get("/api/v1/auth/github/callback")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.80");
                            return req;
                        })
                        .param("code", "valid-oauth-code-12345")
                        .param("state", stateValue)
                        .cookie(new Cookie("gitupskill_oauth_state", stateValue)))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost:3000?auth=connected"))
                .andExpect(header().string(HttpHeaders.LOCATION, not(containsString("gho_secret"))))
                .andReturn();

        String sessionCookieHeader = callbackResult.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(h -> h.startsWith("gitupskill_session="))
                .findFirst()
                .orElseThrow();
        assertThat(sessionCookieHeader)
                .contains("HttpOnly")
                .contains("SameSite=Lax")
                .doesNotContain("gho_secret_upstream_token_never_leaked");

        String sessionJwt = extractCookieValue(sessionCookieHeader, "gitupskill_session");

        // 4. Subsequent /status call with session cookie reports authenticated & OAUTH_OPTIONAL
        mockMvc.perform(get("/api/v1/auth/status")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.80");
                            return req;
                        })
                        .cookie(new Cookie("gitupskill_session", sessionJwt)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("OAUTH_OPTIONAL"))
                .andExpect(jsonPath("$.oauthEnabled").value(true))
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.rateLimitTier").value("AUTHENTICATED"))
                .andExpect(jsonPath("$.user.githubUsername").value("sahin-oguzhan"));
    }

    private static String extractCookieValue(String setCookieHeader, String name) {
        String prefix = name + "=";
        int start = setCookieHeader.indexOf(prefix);
        assertThat(start).isGreaterThanOrEqualTo(0);
        int valueStart = start + prefix.length();
        int end = setCookieHeader.indexOf(';', valueStart);
        return end > 0 ? setCookieHeader.substring(valueStart, end) : setCookieHeader.substring(valueStart);
    }
}
