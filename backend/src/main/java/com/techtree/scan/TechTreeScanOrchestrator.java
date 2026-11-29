package com.techtree.scan;

import com.techtree.common.validation.GitHubUsername;
import com.techtree.domain.BossQuest;
import com.techtree.domain.BossQuestGenerator;
import com.techtree.domain.CharacterRank;
import com.techtree.domain.SkillTreeCatalog;
import com.techtree.domain.TechTreeSnapshot;
import com.techtree.domain.XpCalculationEngine;
import com.techtree.events.DomainEventPublisher;
import com.techtree.events.ScanCompletedEvent;
import com.techtree.events.UserLeveledUpEvent;
import com.techtree.observability.TechTreeMetricsService;
import com.techtree.persistence.TechTreePersistencePort;
import com.techtree.scanner.RepoScannerEngine;
import com.techtree.scanner.ScannerProperties;
import com.techtree.security.AuthenticatedUser;
import com.techtree.security.oauth.GitHubOAuthSessionStore;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * End-to-end scan orchestrator:
 * 1. Scans public GitHub repositories via 6 artifact parsers.
 * 2. Evaluates XP, level, node mastery, and 6-tier rank frame (Bronze -> Silver -> Gold -> Platinum -> Diamond -> Grand Architect).
 * 3. Generates Boss Quests for locked and available frontier nodes.
 * 4. Persists summary to PostgreSQL and full DAG snapshot to MongoDB.
 * 5. Publishes ScanCompletedEvent and (on level/rank progression) UserLeveledUpEvent to Kafka.
 */
@Service
public class TechTreeScanOrchestrator {

    private final RepoScannerEngine scannerEngine;
    private final XpCalculationEngine xpCalculationEngine;
    private final BossQuestGenerator bossQuestGenerator;
    private final SkillTreeCatalog catalog;
    private final TechTreePersistencePort persistencePort;
    private final GitHubOAuthSessionStore oauthSessionStore;
    private final DomainEventPublisher eventPublisher;
    private final TechTreeMetricsService metricsService;
    private final ScannerProperties scannerProperties;
    private final Clock clock;

    public TechTreeScanOrchestrator(
            RepoScannerEngine scannerEngine,
            XpCalculationEngine xpCalculationEngine,
            BossQuestGenerator bossQuestGenerator,
            SkillTreeCatalog catalog,
            TechTreePersistencePort persistencePort,
            GitHubOAuthSessionStore oauthSessionStore,
            DomainEventPublisher eventPublisher,
            TechTreeMetricsService metricsService,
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

    public TechTreeSnapshot scanAndPersist(GitHubUsername targetUsername, AuthenticatedUser optionalCaller) {
        long startNanos = System.nanoTime();
        Optional<TechTreeSnapshot> previous = persistencePort.findLatestByCanonicalUsername(targetUsername.canonical());

        String optionalGitHubToken = optionalCaller != null
                ? oauthSessionStore.find(optionalCaller.tokenId()).orElse(null)
                : null;

        RepoScannerEngine.RepoScanOutput scanOutput = scannerEngine.scanUserRepositories(
                targetUsername, optionalGitHubToken);

        XpCalculationEngine.XpEvaluationResult evaluation = xpCalculationEngine.evaluate(scanOutput.signals());
        List<BossQuest> bossQuests = bossQuestGenerator.generateQuests(
                evaluation.nodes(), scannerProperties.getMaxBossQuests());

        Instant scannedAt = clock.instant();
        TechTreeSnapshot snapshot = new TechTreeSnapshot(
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
                bossQuests);

        TechTreeSnapshot saved = persistencePort.save(snapshot);

        Integer previousLevel = previous.map(TechTreeSnapshot::level).orElse(null);
        CharacterRank previousRank = previous.map(TechTreeSnapshot::characterRank).orElse(null);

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

    public Optional<TechTreeSnapshot> findLatestSnapshot(GitHubUsername targetUsername) {
        return persistencePort.findLatestByCanonicalUsername(targetUsername.canonical());
    }
}
