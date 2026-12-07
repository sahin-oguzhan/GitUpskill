package com.gitupskill.scan.api;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.common.validation.ValidGitHubUsername;
import com.gitupskill.common.web.CorrelationIdFilter;
import com.gitupskill.domain.SkillTreeCatalog;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.scan.GitUpskillScanOrchestrator;
import com.gitupskill.security.AuthenticatedUser;
import com.gitupskill.security.ratelimit.RateLimitService;
import com.gitupskill.security.ratelimit.RateLimitTier;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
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
 * Public zero-login GitUpskill scan, lookup, and catalog endpoints.
 */
@RestController
@Validated
@RequestMapping("/api/v1")
public class PublicScanController {

    private final RateLimitService rateLimitService;
    private final GitUpskillScanOrchestrator scanOrchestrator;
    private final SkillTreeCatalog catalog;

    public PublicScanController(
            RateLimitService rateLimitService,
            GitUpskillScanOrchestrator scanOrchestrator,
            SkillTreeCatalog catalog) {
        this.rateLimitService = rateLimitService;
        this.scanOrchestrator = scanOrchestrator;
        this.catalog = catalog;
    }

    @GetMapping("/public/catalog")
    public ResponseEntity<GitUpskillCatalogResponse> getCatalog() {
        return ResponseEntity.ok(GitUpskillCatalogResponse.of(catalog.allNodes(), catalog.allEdges()));
    }

    @PostMapping("/scans")
    public ResponseEntity<GitUpskillSnapshotResponse> runPublicScan(
            @Valid @RequestBody ScanRequest request,
            Authentication authentication) {
        GitHubUsername parsed = GitHubUsername.parse(request.githubUsername());
        rateLimitService.consumeTargetUsernameQuota(parsed);

        AuthenticatedUser optionalUser = extractUser(authentication);
        GitUpskillSnapshot snapshot = scanOrchestrator.scanAndPersist(parsed, optionalUser);
        return ResponseEntity.ok(GitUpskillSnapshotResponse.fromDomain(snapshot));
    }

    @GetMapping("/public/github/{githubUsername}/tree")
    public ResponseEntity<?> getLatestGitUpskill(
            @PathVariable("githubUsername") @ValidGitHubUsername String rawUsername,
            HttpServletRequest request) {
        GitHubUsername parsed = GitHubUsername.parse(rawUsername);
        return scanOrchestrator.findLatestSnapshot(parsed)
                .<ResponseEntity<?>>map(snapshot -> ResponseEntity.ok(GitUpskillSnapshotResponse.fromDomain(snapshot)))
                .orElseGet(() -> {
                    ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                            HttpStatus.NOT_FOUND,
                            "No GitUpskill scan snapshot exists yet for this GitHub username.");
                    problem.setTitle("GitUpskill Not Found");
                    Object correlationId = request.getAttribute(CorrelationIdFilter.MDC_KEY);
                    if (correlationId != null) {
                        problem.setProperty("correlationId", correlationId.toString());
                    }
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
                });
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

        boolean authenticated = extractUser(authentication) != null;
        ScanValidationResponse response = new ScanValidationResponse(
                username.value(),
                username.canonical(),
                authenticated ? "OPTIONAL_OAUTH_SESSION" : "PUBLIC_ANONYMOUS",
                authenticated ? RateLimitTier.AUTHENTICATED.name() : RateLimitTier.ANONYMOUS.name(),
                "READY_FOR_SCAN");

        return ResponseEntity.ok(response);
    }

    private AuthenticatedUser extractUser(Authentication authentication) {
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        return null;
    }
}
