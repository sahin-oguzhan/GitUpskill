package com.gitupskill.storage.api;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.common.validation.ValidGitHubUsername;
import com.gitupskill.common.web.CorrelationIdFilter;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.persistence.GitUpskillPersistencePort;
import com.gitupskill.security.AuthenticatedUser;
import com.gitupskill.security.ratelimit.RateLimitService;
import com.gitupskill.storage.CardAssetFormat;
import com.gitupskill.storage.CardObjectKeyBuilder;
import com.gitupskill.storage.CardStorageService;
import com.gitupskill.storage.PresignedUrlResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Issues short-lived SigV4 presigned S3 upload/download URLs for rendered holographic cards
 * without routing binary card payloads through the application server.
 */
@RestController
@Validated
@RequestMapping("/api/v1/storage/cards")
public class CardStorageController {

    private final CardStorageService storageService;
    private final GitUpskillPersistencePort persistencePort;
    private final RateLimitService rateLimitService;

    public CardStorageController(
            CardStorageService storageService,
            GitUpskillPersistencePort persistencePort,
            RateLimitService rateLimitService) {
        this.storageService = storageService;
        this.persistencePort = persistencePort;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/presign-upload")
    public ResponseEntity<?> presignUpload(
            @Valid @RequestBody PresignCardUploadRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser caller)) {
            return problemResponse(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication Required",
                    "An authenticated session is required to request card upload URLs.",
                    httpRequest);
        }

        GitHubUsername username = GitHubUsername.parse(request.githubUsername());
        if (!caller.githubUsername().equalsIgnoreCase(username.canonical())) {
            return problemResponse(
                    HttpStatus.FORBIDDEN,
                    "Forbidden",
                    "You may only request card upload URLs for your own authenticated GitHub account.",
                    httpRequest);
        }

        String snapshotId = CardObjectKeyBuilder.validateSnapshotId(request.snapshotId());
        CardAssetFormat format = CardAssetFormat.fromContentType(request.contentType());

        rateLimitService.consumeTargetUsernameQuota(username);

        Optional<GitUpskillSnapshot> latest = persistencePort.findLatestByCanonicalUsername(username.canonical());
        if (latest.isEmpty() || !latest.get().snapshotId().equals(snapshotId)) {
            return problemResponse(
                    HttpStatus.NOT_FOUND,
                    "Snapshot Not Found",
                    "No matching GitUpskill snapshot found for this GitHub username.",
                    httpRequest);
        }

        PresignedUrlResult result = storageService.createPresignedUpload(
                username, snapshotId, format, request.contentLengthBytes());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(result);
    }

    private ResponseEntity<ProblemDetail> problemResponse(
            HttpStatus status,
            String title,
            String detail,
            HttpServletRequest httpRequest) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        Object correlationId = httpRequest.getAttribute(CorrelationIdFilter.MDC_KEY);
        if (correlationId != null) {
            problem.setProperty("correlationId", correlationId.toString());
        }
        return ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .body(problem);
    }

    @GetMapping("/{githubUsername}/{snapshotId}/presign-download")
    public ResponseEntity<PresignedUrlResult> presignDownload(
            @PathVariable("githubUsername") @ValidGitHubUsername String rawUsername,
            @PathVariable("snapshotId") String rawSnapshotId,
            @RequestParam(name = "format", defaultValue = "png") String rawFormat) {
        GitHubUsername username = GitHubUsername.parse(rawUsername);
        String snapshotId = CardObjectKeyBuilder.validateSnapshotId(rawSnapshotId);
        CardAssetFormat format = CardAssetFormat.fromFormatName(rawFormat);

        PresignedUrlResult result = storageService.createPresignedDownload(username, snapshotId, format);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(result);
    }
}
