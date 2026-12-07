package com.gitupskill.security;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.security.ratelimit.RateLimitStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.security.max-request-body-bytes=1024",
        "app.security.rate-limit.anonymous-capacity=3",
        "app.security.rate-limit.anonymous-refill-per-minute=3",
        "app.security.rate-limit.authenticated-capacity=10",
        "app.security.rate-limit.authenticated-refill-per-minute=10",
        "app.security.rate-limit.target-username-capacity=2",
        "app.security.rate-limit.target-username-refill-per-minute=2"
})
class Phase2SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private RateLimitStore rateLimitStore;

    @BeforeEach
    void resetBuckets() {
        rateLimitStore.clear();
    }

    @Test
    void publicZeroLoginFlowWorksWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/auth/status")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.1");
                            return req;
                        }))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Correlation-Id", notNullValue()))
                .andExpect(header().string("X-RateLimit-Limit", "3"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(jsonPath("$.mode").value("PUBLIC_ONLY"))
                .andExpect(jsonPath("$.oauthEnabled").value(false))
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.rateLimitTier").value("ANONYMOUS"));

        mockMvc.perform(post("/api/v1/scans/validate")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.1");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"  OctoCat  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.githubUsername").value("OctoCat"))
                .andExpect(jsonPath("$.canonicalUsername").value("octocat"))
                .andExpect(jsonPath("$.authMode").value("PUBLIC_ANONYMOUS"))
                .andExpect(jsonPath("$.rateLimitTier").value("ANONYMOUS"))
                .andExpect(jsonPath("$.status").value("READY_FOR_SCAN"));
    }

    @Test
    void optionalGithubOAuthReturns503WhenDisabled() throws Exception {
        mockMvc.perform(get("/api/v1/auth/github/login")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.2");
                            return req;
                        }))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Optional GitHub OAuth Disabled"));
    }

    @Test
    void rejectsUnexpectedJsonFieldsInvalidUsernamesAndOversizedBodies() throws Exception {
        // Extra unknown property (mass-assignment / spoofed role)
        mockMvc.perform(post("/api/v1/scans/validate")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.3");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"torvalds\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed Request Body"));

        // Invalid username syntax
        mockMvc.perform(post("/api/v1/scans/validate")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.4");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUsername\":\"bad--username\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"));

        // Invalid path variable
        mockMvc.perform(get("/api/v1/public/github/-leading-dash/validate")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.5");
                            return req;
                        }))
                .andExpect(status().isBadRequest());

        // Oversized body (> 1024 bytes in test config)
        String oversized = "{\"githubUsername\":\"" + "a".repeat(1200) + "\"}";
        mockMvc.perform(post("/api/v1/scans/validate")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.6");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(oversized))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.title").value("Payload Too Large"));
    }

    @Test
    void rejectsInvalidBearerWithoutEchoingTokenAndRevokesOnLogout() throws Exception {
        String bogusToken = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.invalid-signature-value";
        mockMvc.perform(get("/api/v1/auth/status")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.7");
                            return req;
                        })
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + bogusToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail", not(containsString(bogusToken))));

        // Valid token works and upgrades rate-limit tier
        JwtTokenService.IssuedToken issued = jwtTokenService.issueToken(
                "777", GitHubUsername.parse("sahin-oguzhan"), "https://avatars.githubusercontent.com/u/777");

        mockMvc.perform(get("/api/v1/auth/status")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.7");
                            return req;
                        })
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + issued.token()))
                .andExpect(status().isOk())
                .andExpect(header().string("X-RateLimit-Limit", "10"))
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.rateLimitTier").value("AUTHENTICATED"))
                .andExpect(jsonPath("$.user.githubUsername").value("sahin-oguzhan"));

        // Logout revokes token immediately
        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.7");
                            return req;
                        })
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + issued.token()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/auth/status")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.7");
                            return req;
                        })
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + issued.token()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void blocksCrossOriginCookieLogoutCsrf() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.8");
                            return req;
                        })
                        .header(HttpHeaders.ORIGIN, "https://evil.example"))
                .andExpect(status().isForbidden());
    }

    @Test
    void enforcesAnonymousIpAndTargetUsernameRateLimitsSeparatelyFromAuthenticatedUsers() throws Exception {
        String ip = "198.51.100.40";

        // 3 anonymous requests allowed (ignores spoofed X-Rate-Limit-Tier header)
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(get("/api/v1/auth/status")
                            .with(req -> {
                                req.setRemoteAddr(ip);
                                return req;
                            })
                            .header("X-Rate-Limit-Tier", "AUTHENTICATED"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("X-RateLimit-Limit", "3"));
        }

        // 4th anonymous request from same IP -> 429 Too Many Requests with Retry-After
        mockMvc.perform(get("/api/v1/auth/status")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        }))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.scope").value("ip"));

        // Authenticated user from the SAME IP uses their dedicated verified user quota (limit=10)
        JwtTokenService.IssuedToken issued = jwtTokenService.issueToken(
                "9001", GitHubUsername.parse("torvalds"), null);
        mockMvc.perform(get("/api/v1/auth/status")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + issued.token()))
                .andExpect(status().isOk())
                .andExpect(header().string("X-RateLimit-Limit", "10"));

        // Target username quota (capacity=2) enforced across different caller IPs
        for (int i = 0; i < 2; i++) {
            final int ipOctet = 50 + i;
            mockMvc.perform(get("/api/v1/public/github/popular-user/validate")
                            .with(req -> {
                                req.setRemoteAddr("198.51.100." + ipOctet);
                                return req;
                            }))
                    .andExpect(status().isOk());
        }

        // 3rd lookup for same canonical username ("POPULAR-USER") from a 3rd IP -> 429 target_username
        mockMvc.perform(get("/api/v1/public/github/POPULAR-USER/validate")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.55");
                            return req;
                        }))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.scope").value("target_username"));
    }
}
