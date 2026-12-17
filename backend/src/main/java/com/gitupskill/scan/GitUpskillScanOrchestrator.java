package com.gitupskill.scan;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.domain.BossQuest;
import com.gitupskill.domain.BossQuestGenerator;
import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.SkillTreeCatalog;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.domain.XpCalculationEngine;
import com.gitupskill.events.DomainEventPublisher;
import com.gitupskill.events.ScanCompletedEvent;
import com.gitupskill.events.UserLeveledUpEvent;
import com.gitupskill.observability.GitUpskillMetricsService;
import com.gitupskill.persistence.GitUpskillPersistencePort;
import com.gitupskill.scanner.RepoScannerEngine;
import com.gitupskill.scanner.ScannerProperties;
import com.gitupskill.security.AuthenticatedUser;
import com.gitupskill.security.oauth.GitHubOAuthSessionStore;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * End-to-end scan orchestrator:
 * 1. Scans public GitHub repositories via 6 artifact parsers.
 * 2. Evaluates XP, level, node mastery, and 6-tier rank frame (Bronze -> Silver -> Gold -> Platinum -> Diamond -> Grand Architect).
 * 3. Generates Boss Quests for locked and available frontier nodes.
 * 4. Persists profile summary and latest full DAG snapshot atomically to PostgreSQL.
 * 5. Publishes ScanCompletedEvent and (on level/rank progression) UserLeveledUpEvent to Kafka.
 */
@Service
public class GitUpskillScanOrchestrator {

    private final RepoScannerEngine scannerEngine;
    private final XpCalculationEngine xpCalculationEngine;
    private final BossQuestGenerator bossQuestGenerator;
    private final SkillTreeCatalog catalog;
    private final GitUpskillPersistencePort persistencePort;
    private final GitHubOAuthSessionStore oauthSessionStore;
    private final DomainEventPublisher eventPublisher;
    private final GitUpskillMetricsService metricsService;
    private final ScannerProperties scannerProperties;
    private final Clock clock;
    private final ConcurrentHashMap<String, CompletableFuture<GitUpskillSnapshot>> inFlightScans =
            new ConcurrentHashMap<>();

    public GitUpskillScanOrchestrator(
            RepoScannerEngine scannerEngine,
            XpCalculationEngine xpCalculationEngine,
            BossQuestGenerator bossQuestGenerator,
            SkillTreeCatalog catalog,
            GitUpskillPersistencePort persistencePort,
            GitHubOAuthSessionStore oauthSessionStore,
            DomainEventPublisher eventPublisher,
            GitUpskillMetricsService metricsService,
            ScannerProperties scannerProperties,
            Clock clock) {
        this.scannerEngine = scannerEngine;
        this.xpCalculationEngine = xpCalculationEngine;
        this.bossQuestGenerator = bossQuestGenerator;
        this.catalog = catalog;
        this.persistencePort = persistencePort;
        this.oauthSessionStore = oauthSessionStore;
        this.eventPublisher = eventPublisher;
        this.metricsService = metricsService;
        this.scannerProperties = scannerProperties;
        this.clock = clock;
    }

    private static final Set<String> BLOCKED_SCAN_USERNAMES = Set.of("github");

    public GitUpskillSnapshot scanAndPersist(GitHubUsername targetUsername, AuthenticatedUser optionalCaller) {
        return scanAndPersistInternal(targetUsername, optionalCaller, false);
    }

    /**
     * Forces a fresh repository scan and persistence update, bypassing the TTL cache.
     * Used by background scheduled rescans and engine-version upgrade sweeps.
     */
    public GitUpskillSnapshot forceRescan(GitHubUsername targetUsername) {
        return scanAndPersistInternal(targetUsername, null, true);
    }

    private GitUpskillSnapshot scanAndPersistInternal(
            GitHubUsername targetUsername,
            AuthenticatedUser optionalCaller,
            boolean bypassCache) {
        String canonical = targetUsername.canonical();
        if (BLOCKED_SCAN_USERNAMES.contains(canonical)) {
            throw new BlockedScanUsernameException(
                    "The 'github' account cannot be scanned because it is a platform account rather than an individual developer.");
        }
        if (!bypassCache) {
            Optional<GitUpskillSnapshot> cached = findFreshCachedSnapshot(canonical);
            if (cached.isPresent()) {
                return cached.get();
            }
        }

        CompletableFuture<GitUpskillSnapshot> leaderFuture = new CompletableFuture<>();
        CompletableFuture<GitUpskillSnapshot> existing = inFlightScans.putIfAbsent(canonical, leaderFuture);
        if (existing != null) {
            return awaitFuture(existing);
        }

        try {
            // Re-check cache in case another request completed just before putIfAbsent
            Optional<GitUpskillSnapshot> rechecked = bypassCache
                    ? Optional.empty()
                    : findFreshCachedSnapshot(canonical);
            GitUpskillSnapshot result = rechecked.orElseGet(() -> executeFreshScan(targetUsername, optionalCaller, bypassCache));
            leaderFuture.complete(result);
            return result;
        } catch (Throwable ex) {
            leaderFuture.completeExceptionally(ex);
            throw ex;
        } finally {
            inFlightScans.remove(canonical, leaderFuture);
        }
    }

    private Optional<GitUpskillSnapshot> findFreshCachedSnapshot(String canonicalUsername) {
        int ttlHours = scannerProperties.getCacheTtlHours();
        if (ttlHours <= 0) {
            return Optional.empty();
        }
        int storedEngineVersion = persistencePort.findEngineVersion(canonicalUsername)
                .orElse(scannerProperties.getEngineVersion());
        if (storedEngineVersion < scannerProperties.getEngineVersion()) {
            return Optional.empty();
        }
        Instant cutoff = clock.instant().minus(Duration.ofHours(ttlHours));
        return persistencePort.findLatestByCanonicalUsername(canonicalUsername)
                .filter(snapshot -> snapshot.scannedAt() != null && snapshot.scannedAt().isAfter(cutoff));
    }

    private GitUpskillSnapshot awaitFuture(CompletableFuture<GitUpskillSnapshot> future) {
        try {
            return future.join();
        } catch (CompletionException ex) {
            if (ex.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (ex.getCause() instanceof Error error) {
                throw error;
            }
            throw ex;
        }
    }

    private GitUpskillSnapshot executeFreshScan(
            GitHubUsername targetUsername,
            AuthenticatedUser optionalCaller,
            boolean backgroundRescan) {
        long startNanos = System.nanoTime();
        Optional<GitUpskillSnapshot> previous = persistencePort.findLatestByCanonicalUsername(targetUsername.canonical());

        String optionalGitHubToken = optionalCaller != null
                ? oauthSessionStore.find(optionalCaller.tokenId()).orElse(null)
                : null;

        RepoScannerEngine.RepoScanOutput scanOutput = scannerEngine.scanUserRepositories(
                targetUsername, optionalGitHubToken);

        XpCalculationEngine.XpEvaluationResult evaluation = xpCalculationEngine.evaluate(
                scanOutput.signals(), scanOutput.accountMetrics());
        List<BossQuest> bossQuests = bossQuestGenerator.generateAllQuests(evaluation.nodes());

        Instant scannedAt = clock.instant();
        GitUpskillSnapshot snapshot = new GitUpskillSnapshot(
                UUID.randomUUID().toString(),
                targetUsername.value(),
                targetUsername.canonical(),
                scannedAt,
                evaluation.totalXp(),
                evaluation.level(),
                evaluation.currentLevelFloorXp(),
                evaluation.nextLevelXp(),
                evaluation.progressPercent(),
                evaluation.characterRank(),
                evaluation.unlockedNodesCount(),
                evaluation.totalNodesCount(),
                scanOutput.scannedRepositories(),
                evaluation.nodes(),
                catalog.allEdges(),
                bossQuests,
                evaluation.breadthScore(),
                evaluation.depthScore(),
                evaluation.breadthXp(),
                evaluation.depthXp(),
                evaluation.impactXp(),
                evaluation.publicReposCount(),
                evaluation.totalStars(),
                evaluation.accountAgeYears());

        GitUpskillSnapshot saved = persistencePort.save(
                snapshot,
                scannerProperties.getEngineVersion(),
                !backgroundRescan);

        Integer previousLevel = previous.map(GitUpskillSnapshot::level).orElse(null);
        CharacterRank previousRank = previous.map(GitUpskillSnapshot::characterRank).orElse(null);

        eventPublisher.publishScanCompleted(new ScanCompletedEvent(
                UUID.randomUUID().toString(),
                "1.0",
                saved.snapshotId(),
                saved.canonicalUsername(),
                saved.githubUsername(),
                saved.totalXp(),
                saved.level(),
                previousLevel,
                saved.characterRank(),
                previousRank,
                saved.unlockedNodesCount(),
                saved.scannedRepositories().size(),
                scannedAt));

        if (previous.isPresent()
                && (saved.level() > previous.get().level()
                        || saved.characterRank() != previous.get().characterRank())) {
            eventPublisher.publishUserLeveledUp(new UserLeveledUpEvent(
                    UUID.randomUUID().toString(),
                    "1.0",
                    saved.canonicalUsername(),
                    saved.githubUsername(),
                    previous.get().level(),
                    saved.level(),
                    previous.get().characterRank(),
                    saved.characterRank(),
                    saved.totalXp(),
                    scannedAt));
            metricsService.recordLevelUp(saved.characterRank());
        }

        metricsService.recordScanCompleted(
                saved.characterRank(),
                Duration.ofNanos(Math.max(0L, System.nanoTime() - startNanos)));

        return saved;
    }

    public Optional<GitUpskillSnapshot> findLatestSnapshot(GitHubUsername targetUsername) {
        return persistencePort.findLatestByCanonicalUsername(targetUsername.canonical());
    }

    public static final class BlockedScanUsernameException extends RuntimeException {
        public BlockedScanUsernameException(String message) {
            super(message);
        }
    }
}
