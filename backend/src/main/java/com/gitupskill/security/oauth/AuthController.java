package com.gitupskill.security.oauth;

import com.gitupskill.common.web.CorrelationIdFilter;
import com.gitupskill.security.AuthenticatedUser;
import com.gitupskill.security.JwtTokenService;
import com.gitupskill.security.SecurityProperties;
import com.gitupskill.security.ratelimit.RateLimitTier;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final GitHubOAuthService oauthService;
    private final JwtTokenService jwtTokenService;
    private final GitHubOAuthSessionStore sessionStore;
    private final SecurityProperties properties;

    public AuthController(
            GitHubOAuthService oauthService,
            JwtTokenService jwtTokenService,
            GitHubOAuthSessionStore sessionStore,
            SecurityProperties properties) {
        this.oauthService = oauthService;
        this.jwtTokenService = jwtTokenService;
        this.sessionStore = sessionStore;
        this.properties = properties;
    }

    @GetMapping("/status")
    public ResponseEntity<AuthStatusResponse> status(Authentication authentication) {
        AuthenticatedUser user = extractUser(authentication);
        boolean oauthEnabled = oauthService.isEnabled();
        String mode = oauthEnabled ? "OAUTH_OPTIONAL" : "PUBLIC_ONLY";

        AuthStatusResponse body = new AuthStatusResponse(
                mode,
                oauthEnabled,
                user != null,
                user != null ? RateLimitTier.AUTHENTICATED.name() : RateLimitTier.ANONYMOUS.name(),
                user != null ? new UserView(user.githubUsername(), user.avatarUrl()) : null);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(body);
    }

    @GetMapping("/github/login")
    public ResponseEntity<?> githubLogin(HttpServletRequest request) {
        if (!oauthService.isEnabled()) {
            return oauthDisabledProblem(request);
        }
        GitHubOAuthService.OAuthLoginStart loginStart = oauthService.startLogin();
        return ResponseEntity.status(HttpStatus.FOUND)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, loginStart.stateCookie().toString())
                .location(URI.create(loginStart.authorizeUrl()))
                .build();
    }

    @GetMapping("/github/callback")
    public ResponseEntity<?> githubCallback(
            @RequestParam(name = "code", required = false) String code,
            @RequestParam(name = "state", required = false) String state,
            HttpServletRequest request) {
        if (!oauthService.isEnabled()) {
            return oauthDisabledProblem(request);
        }

        String stateCookie = readCookie(request, properties.getGithubOauth().getStateCookieName());
        try {
            GitHubOAuthService.OAuthCallbackResult result = oauthService.completeCallback(code, state, stateCookie);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .cacheControl(CacheControl.noStore())
                    .header(HttpHeaders.SET_COOKIE, result.sessionCookie().toString())
                    .header(HttpHeaders.SET_COOKIE, result.clearStateCookie().toString())
                    .location(URI.create(result.redirectTarget()))
                    .build();
        } catch (GitHubOAuthService.InvalidOAuthStateException | IllegalArgumentException ex) {
            ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "OAuth Callback Rejected",
                    "Invalid or expired OAuth state or authorization code.", request);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .cacheControl(CacheControl.noStore())
                    .header(HttpHeaders.SET_COOKIE, oauthService.buildClearStateCookie().toString())
                    .body(problem);
        } catch (GitHubOAuthClient.GitHubOAuthException ex) {
            ProblemDetail problem = problem(HttpStatus.BAD_GATEWAY, "GitHub OAuth Unavailable",
                    "Unable to complete GitHub authentication at this time.", request);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .cacheControl(CacheControl.noStore())
                    .header(HttpHeaders.SET_COOKIE, oauthService.buildClearStateCookie().toString())
                    .body(problem);
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(Authentication authentication, HttpServletRequest request) {
        if (!isAllowedCsrfOrigin(request)) {
            ProblemDetail problem = problem(HttpStatus.FORBIDDEN, "Origin Not Allowed",
                    "Cross-origin state-changing request rejected.", request);
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .cacheControl(CacheControl.noStore())
                    .body(problem);
        }

        AuthenticatedUser user = extractUser(authentication);
        if (user != null) {
            jwtTokenService.revokeTokenId(user.tokenId());
            sessionStore.remove(user.tokenId());
        }

        return ResponseEntity.noContent()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, oauthService.buildClearSessionCookie().toString())
                .build();
    }

    private boolean isAllowedCsrfOrigin(HttpServletRequest request) {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return true;
        }
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin == null || origin.isBlank()) {
            return true;
        }
        return properties.getCors().getAllowedOrigins().contains(origin.trim());
    }

    private ResponseEntity<ProblemDetail> oauthDisabledProblem(HttpServletRequest request) {
        ProblemDetail problem = problem(HttpStatus.SERVICE_UNAVAILABLE, "Optional GitHub OAuth Disabled",
                "GitHub OAuth is optional and currently disabled. Public username lookup remains available without login.",
                request);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .cacheControl(CacheControl.noStore())
                .body(problem);
    }

    private AuthenticatedUser extractUser(Authentication authentication) {
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        return null;
    }

    private String readCookie(HttpServletRequest request, String cookieName) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        Object correlationId = request.getAttribute(CorrelationIdFilter.MDC_KEY);
        if (correlationId != null) {
            problem.setProperty("correlationId", correlationId.toString());
        }
        return problem;
    }

    public record UserView(String githubUsername, String avatarUrl) {
    }

    public record AuthStatusResponse(
            String mode,
            boolean oauthEnabled,
            boolean authenticated,
            String rateLimitTier,
            UserView user) {
    }
}
