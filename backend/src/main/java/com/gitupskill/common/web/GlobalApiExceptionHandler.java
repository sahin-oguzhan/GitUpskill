package com.gitupskill.common.web;

import com.gitupskill.scan.GitUpskillScanOrchestrator;
import com.gitupskill.scanner.GitHubRepoClient;
import com.gitupskill.security.SecurityProperties;
import com.gitupskill.security.ratelimit.RateLimitExceededException;
import com.gitupskill.storage.CardStorageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

/**
 * Produces sanitized RFC 7807 ProblemDetail responses without echoing secrets,
 * raw tokens, stack traces, or internal exception details.
 */
@RestControllerAdvice
public class GlobalApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalApiExceptionHandler.class);

    private final SecurityProperties securityProperties;

    public GlobalApiExceptionHandler(SecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        List<String> fields = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .toList();
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation Failed",
                "One or more request fields failed validation.", request);
        problem.setProperty("errors", fields);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler({
            ConstraintViolationException.class,
            HandlerMethodValidationException.class,
            IllegalArgumentException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ProblemDetail> handleInvalidInput(
            Exception ex,
            HttpServletRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Invalid Request",
                "The request contains invalid or missing parameters.", request);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleUnreadableBody(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {
        if (ex.getCause() instanceof RequestBodySizeLimitFilter.PayloadTooLargeException
                || ex.getMostSpecificCause() instanceof RequestBodySizeLimitFilter.PayloadTooLargeException) {
            ProblemDetail problem = problem(HttpStatus.PAYLOAD_TOO_LARGE, "Payload Too Large",
                    "Request body exceeds maximum allowed size.", request);
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(problem);
        }
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Malformed Request Body",
                "Request body is malformed or contains unsupported properties.", request);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleRateLimit(
            RateLimitExceededException ex,
            HttpServletRequest request) {
        ProblemDetail problem = problem(HttpStatus.TOO_MANY_REQUESTS, "Rate Limit Exceeded",
                "Too many requests. Retry after the indicated delay.", request);
        problem.setProperty("retryAfterSeconds", ex.decision().retryAfterSeconds());
        problem.setProperty("scope", ex.scope());

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, String.valueOf(ex.decision().retryAfterSeconds()));
        headers.set("X-RateLimit-Limit", String.valueOf(ex.decision().limit()));
        headers.set("X-RateLimit-Remaining", String.valueOf(ex.decision().remaining()));
        headers.set("X-RateLimit-Reset", String.valueOf(ex.decision().resetEpochSeconds()));
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).headers(headers).body(problem);
    }

    @ExceptionHandler(GitHubRepoClient.GitHubUserNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleGitHubUserNotFound(
            GitHubRepoClient.GitHubUserNotFoundException ex,
            HttpServletRequest request) {
        ProblemDetail problem = problem(HttpStatus.NOT_FOUND, "GitHub User Not Found",
                "The requested GitHub username does not exist or has no accessible public profile.", request);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(GitUpskillScanOrchestrator.BlockedScanUsernameException.class)
    public ResponseEntity<ProblemDetail> handleBlockedScanUsername(
            GitUpskillScanOrchestrator.BlockedScanUsernameException ex,
            HttpServletRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Unsupported GitHub Account",
                ex.getMessage(), request);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(GitHubRepoClient.GitHubUpstreamRateLimitException.class)
    public ResponseEntity<ProblemDetail> handleGitHubUpstreamRateLimit(
            GitHubRepoClient.GitHubUpstreamRateLimitException ex,
            HttpServletRequest request) {
        boolean oauthEnabled = securityProperties.getGithubOauth().isConfiguredAndEnabled();
        Long retryAfterSeconds = ex.retryAfterSeconds();

        log.warn("Upstream GitHub rate limit reached username={} status={} remaining={} retryAfterSeconds={} secondary={} oauthEnabled={} path={}",
                ex.username() != null ? ex.username() : "unknown",
                ex.statusCode(),
                ex.remaining() != null ? ex.remaining() : "unknown",
                retryAfterSeconds != null ? retryAfterSeconds : "unknown",
                ex.secondaryLimit(),
                oauthEnabled,
                request.getRequestURI());

        String detail = buildUpstreamRateLimitDetail(retryAfterSeconds, oauthEnabled);
        ProblemDetail problem = problem(HttpStatus.TOO_MANY_REQUESTS, "GitHub API Rate Limit Reached", detail, request);

        ResponseEntity.BodyBuilder responseBuilder = ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS);
        if (retryAfterSeconds != null && retryAfterSeconds > 0) {
            problem.setProperty("retryAfterSeconds", retryAfterSeconds);
            responseBuilder.header(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        }
        return responseBuilder.body(problem);
    }

    private static String buildUpstreamRateLimitDetail(Long retryAfterSeconds, boolean oauthEnabled) {
        String waitHint;
        if (retryAfterSeconds != null && retryAfterSeconds >= 60) {
            long minutes = Math.max(1L, (retryAfterSeconds + 59L) / 60L);
            waitHint = "Try again in about " + minutes + (minutes == 1 ? " minute" : " minutes");
        } else if (retryAfterSeconds != null && retryAfterSeconds > 0) {
            waitHint = "Try again in " + retryAfterSeconds + (retryAfterSeconds == 1 ? " second" : " seconds");
        } else {
            waitHint = "Try again later";
        }
        return oauthEnabled
                ? "GitHub API rate limit reached. " + waitHint + " or connect optional GitHub OAuth."
                : "GitHub API rate limit reached. " + waitHint + ".";
    }

    @ExceptionHandler(GitHubRepoClient.GitHubScanException.class)
    public ResponseEntity<ProblemDetail> handleGitHubScanFailure(
            GitHubRepoClient.GitHubScanException ex,
            HttpServletRequest request) {
        log.warn("Upstream GitHub scan failure class={} message={}", ex.getClass().getSimpleName(), ex.getMessage());
        ProblemDetail problem = problem(HttpStatus.BAD_GATEWAY, "GitHub Scan Unavailable",
                "Unable to scan public GitHub repositories at this time.", request);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(problem);
    }

    @ExceptionHandler(CardStorageService.CardAssetNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleCardAssetNotFound(
            CardStorageService.CardAssetNotFoundException ex,
            HttpServletRequest request) {
        ProblemDetail problem = problem(HttpStatus.NOT_FOUND, "Card Asset Not Found",
                "The requested holographic card asset does not exist.", request);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(CardStorageService.CardStorageException.class)
    public ResponseEntity<ProblemDetail> handleCardStorageFailure(
            CardStorageService.CardStorageException ex,
            HttpServletRequest request) {
        log.warn("Object storage operation failed class={}", ex.getClass().getSimpleName());
        ProblemDetail problem = problem(HttpStatus.BAD_GATEWAY, "Object Storage Unavailable",
                "Unable to access card asset storage at this time.", request);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(problem);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(
            NoResourceFoundException ex,
            HttpServletRequest request) {
        ProblemDetail problem = problem(HttpStatus.NOT_FOUND, "Not Found",
                "The requested resource was not found.", request);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request) {
        ProblemDetail problem = problem(HttpStatus.METHOD_NOT_ALLOWED, "Method Not Allowed",
                "HTTP method is not supported for this endpoint.", request);
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(
            Exception ex,
            HttpServletRequest request) {
        log.error("Unhandled API exception class={} path={}", ex.getClass().getSimpleName(), request.getRequestURI());
        ProblemDetail problem = problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "An unexpected error occurred.", request);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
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
}
