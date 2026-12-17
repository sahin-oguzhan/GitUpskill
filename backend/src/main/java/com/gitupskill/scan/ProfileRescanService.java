package com.gitupskill.scan;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.persistence.GitUpskillPersistencePort;
import com.gitupskill.scanner.GitHubRepoClient.GitHubUpstreamRateLimitException;
import com.gitupskill.scanner.GitHubRepoClient.GitHubUserNotFoundException;
import com.gitupskill.scanner.ScannerProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Coordinates bounded, rate-limit-aware background rescans for:
 * 1) Weekly stale-profile refreshes (profiles not scanned within {@code rescanStaleDays}), and
 * 2) Engine-version upgrades (profiles scanned on an older {@code engineVersion} after new skills/XP rules ship).
 */
@Service
public class ProfileRescanService {

    private static final Logger log = LoggerFactory.getLogger(ProfileRescanService.class);
    private static final long DEFAULT_COOLDOWN_SECONDS = 300L;
    private static final long MIN_COOLDOWN_SECONDS = 60L;
    private static final long MAX_COOLDOWN_SECONDS = 3600L;

    private final GitUpskillPersistencePort persistencePort;
    private final GitUpskillScanOrchestrator scanOrchestrator;
    private final ScannerProperties scannerProperties;
    private final Clock clock;
    private final Sleeper sleeper;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicReference<Instant> rateLimitCooldownUntil = new AtomicReference<>(Instant.EPOCH);

    @org.springframework.beans.factory.annotation.Autowired
    public ProfileRescanService(
            GitUpskillPersistencePort persistencePort,
            GitUpskillScanOrchestrator scanOrchestrator,
            ScannerProperties scannerProperties,
            Clock clock) {
        this(persistencePort, scanOrchestrator, scannerProperties, clock, Thread::sleep);
    }

    ProfileRescanService(
            GitUpskillPersistencePort persistencePort,
            GitUpskillScanOrchestrator scanOrchestrator,
            ScannerProperties scannerProperties,
            Clock clock,
            Sleeper sleeper) {
        this.persistencePort = persistencePort;
        this.scanOrchestrator = scanOrchestrator;
        this.scannerProperties = scannerProperties;
        this.clock = clock;
        this.sleeper = sleeper;
    }

    public RescanBatchResult runRescanBatch(boolean includeStaleWeekly) {
        if (!scannerProperties.isRescanEnabled()) {
            return new RescanBatchResult(0, 0, 0, false);
        }

        Instant now = clock.instant();
        Instant cooldownUntil = rateLimitCooldownUntil.get();
        if (now.isBefore(cooldownUntil)) {
            log.info("Skipping background rescan batch until {} due to GitHub rate-limit cooldown.", cooldownUntil);
            return new RescanBatchResult(0, 0, 0, true);
        }

        if (!running.compareAndSet(false, true)) {
            log.debug("Background rescan batch already in progress; skipping overlapping trigger.");
            return new RescanBatchResult(0, 0, 0, false);
        }

        try {
            int targetVersion = scannerProperties.getEngineVersion();
            int batchSize = Math.max(1, scannerProperties.getRescanBatchSize());
            int staleDays = Math.max(1, scannerProperties.getRescanStaleDays());
            Instant staleBefore = includeStaleWeekly
                    ? now.minus(Duration.ofDays(staleDays))
                    : Instant.EPOCH;

            List<String> candidates = persistencePort.findUsernamesNeedingRescan(targetVersion, staleBefore, batchSize);
            if (candidates.isEmpty()) {
                return new RescanBatchResult(0, 0, 0, false);
            }

            int attempted = 0;
            int succeeded = 0;
            int failed = 0;
            boolean rateLimited = false;
            long delayMs = Math.max(0L, scannerProperties.getRescanDelayMs());

            for (int i = 0; i < candidates.size(); i++) {
                String rawUsername = candidates.get(i);
                attempted++;
                try {
                    GitHubUsername username = GitHubUsername.parse(rawUsername);
                    scanOrchestrator.forceRescan(username);
                    succeeded++;
                } catch (GitHubUpstreamRateLimitException ex) {
                    long cooldownSeconds = clampCooldown(ex.retryAfterSeconds());
                    Instant nextAllowed = clock.instant().plusSeconds(cooldownSeconds);
                    rateLimitCooldownUntil.set(nextAllowed);
                    rateLimited = true;
                    log.warn("GitHub rate limit reached during background rescan on user '{}'; pausing rescans until {}.",
                            rawUsername, nextAllowed);
                    break;
                } catch (GitHubUserNotFoundException | GitUpskillScanOrchestrator.BlockedScanUsernameException ex) {
                    failed++;
                    log.warn("Skipping background rescan for unavailable user '{}': {}", rawUsername, ex.getMessage());
                } catch (RuntimeException ex) {
                    failed++;
                    log.warn("Background rescan failed for user '{}': {}", rawUsername, ex.getMessage());
                }

                if (delayMs > 0 && i + 1 < candidates.size()) {
                    try {
                        sleeper.sleep(delayMs);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }

            log.info("Background rescan batch finished (includeStaleWeekly={}, attempted={}, succeeded={}, failed={}, rateLimited={}).",
                    includeStaleWeekly, attempted, succeeded, failed, rateLimited);
            return new RescanBatchResult(attempted, succeeded, failed, rateLimited);
        } finally {
            running.set(false);
        }
    }

    private static long clampCooldown(Long retryAfterSeconds) {
        if (retryAfterSeconds == null || retryAfterSeconds <= 0) {
            return DEFAULT_COOLDOWN_SECONDS;
        }
        return Math.max(MIN_COOLDOWN_SECONDS, Math.min(MAX_COOLDOWN_SECONDS, retryAfterSeconds));
    }

    @FunctionalInterface
    interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    public record RescanBatchResult(int attempted, int succeeded, int failed, boolean rateLimited) {
    }
}
