package com.techtree.scan.api;

import com.techtree.common.validation.GitHubUsername;
import com.techtree.common.validation.ValidGitHubUsername;
import com.techtree.security.AuthenticatedUser;
import com.techtree.security.ratelimit.RateLimitService;
import com.techtree.security.ratelimit.RateLimitTier;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Zero-login public entrypoints for validating and rate-limiting githubUsername requests
 * ahead of Phase 3's Repo Scanner & Parser Engine.
 */
@RestController
@Validated
@RequestMapping("/api/v1")
public class PublicScanController {

    private final RateLimitService rateLimitService;

    public PublicScanController(RateLimitService rateLimitService) {
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/scans/validate")
    public ResponseEntity<ScanValidationResponse> validateScanRequest(
            @Valid @RequestBody ScanValidationRequest request,
            Authentication authentication) {
        GitHubUsername parsed = GitHubUsername.parse(request.githubUsername());
        return respondAfterTargetRateLimit(parsed, authentication);
    }

    @GetMapping("/public/github/{githubUsername}/validate")
    public ResponseEntity<ScanValidationResponse> validateUsernamePath(
            @PathVariable("githubUsername") @ValidGitHubUsername String rawUsername,
            Authentication authentication) {
        GitHubUsername parsed = GitHubUsername.parse(rawUsername);
        return respondAfterTargetRateLimit(parsed, authentication);
    }

    private ResponseEntity<ScanValidationResponse> respondAfterTargetRateLimit(
            GitHubUsername username,
            Authentication authentication) {
        rateLimitService.consumeTargetUsernameQuota(username);

        boolean authenticated = authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof AuthenticatedUser;

        ScanValidationResponse response = new ScanValidationResponse(
                username.value(),
                username.canonical(),
                authenticated ? "OPTIONAL_OAUTH_SESSION" : "PUBLIC_ANONYMOUS",
                authenticated ? RateLimitTier.AUTHENTICATED.name() : RateLimitTier.ANONYMOUS.name(),
                "READY_FOR_SCAN");

        return ResponseEntity.ok(response);
    }
}
