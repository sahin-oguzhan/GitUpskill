package com.techtree.scan.api;

import com.techtree.common.validation.GitHubUsername;
import com.techtree.common.validation.ValidGitHubUsername;
import com.techtree.common.web.CorrelationIdFilter;
import com.techtree.domain.SkillTreeCatalog;
import com.techtree.domain.TechTreeSnapshot;
import com.techtree.scan.TechTreeScanOrchestrator;
import com.techtree.security.AuthenticatedUser;
import com.techtree.security.ratelimit.RateLimitService;
import com.techtree.security.ratelimit.RateLimitTier;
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
 * Public zero-login TechTree scan, lookup, and catalog endpoints.
 */
@RestController
@Validated
@RequestMapping("/api/v1")
public class PublicScanController {

    private final RateLimitService rateLimitService;
    private final TechTreeScanOrchestrator scanOrchestrator;
    private final SkillTreeCatalog catalog;

    public PublicScanController(
            RateLimitService rateLimitService,
            TechTreeScanOrchestrator scanOrchestrator,
            SkillTreeCatalog catalog) {
        this.rateLimitService = rateLimitService;
        this.scanOrchestrator = scanOrchestrator;
        this.catalog = catalog;
    }

    @GetMapping("/public/catalog")
    public ResponseEntity<TechTreeCatalogResponse> getCatalog() {
        return ResponseEntity.ok(TechTreeCatalogResponse.of(catalog.allNodes(), catalog.allEdges()));
    }

    @PostMapping("/scans")
    public ResponseEntity<TechTreeSnapshotResponse> runPublicScan(
            @Valid @RequestBody ScanRequest request,
            Authentication authentication) {
        GitHubUsername parsed = GitHubUsername.parse(request.githubUsername());
        rateLimitService.consumeTargetUsernameQuota(parsed);

        AuthenticatedUser optionalUser = extractUser(authentication);
        TechTreeSnapshot snapshot = scanOrchestrator.scanAndPersist(parsed, optionalUser);
        return ResponseEntity.ok(TechTreeSnapshotResponse.fromDomain(snapshot));
    }

    @GetMapping("/public/github/{githubUsername}/tree")
    public ResponseEntity<?> getLatestTechTree(
            @PathVariable("githubUsername") @ValidGitHubUsername String rawUsername,
            HttpServletRequest request) {
        GitHubUsername parsed = GitHubUsername.parse(rawUsername);
        return scanOrchestrator.findLatestSnapshot(parsed)
                .<ResponseEntity<?>>map(snapshot -> ResponseEntity.ok(TechTreeSnapshotResponse.fromDomain(snapshot)))
                .orElseGet(() -> {
                    ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                            HttpStatus.NOT_FOUND,
                            "No TechTree scan snapshot exists yet for this GitHub username.");
                    problem.setTitle("TechTree Not Found");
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
