package com.techtree.scan;

import com.techtree.common.validation.GitHubUsername;
import com.techtree.domain.BossQuest;
import com.techtree.domain.BossQuestGenerator;
import com.techtree.domain.SkillTreeCatalog;
import com.techtree.domain.TechTreeSnapshot;
import com.techtree.domain.XpCalculationEngine;
import com.techtree.persistence.TechTreePersistencePort;
import com.techtree.scanner.RepoScannerEngine;
import com.techtree.scanner.ScannerProperties;
import com.techtree.security.AuthenticatedUser;
import com.techtree.security.oauth.GitHubOAuthSessionStore;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * End-to-end Phase 3 scan orchestrator:
 * 1. Scans public GitHub repositories via 6 artifact parsers (using optional server-side OAuth token if present).
 * 2. Evaluates XP, level, node mastery, and RPG character rank (Çırak -> Battlemage -> Grand Architect).
 * 3. Generates Boss Quests for locked and available frontier nodes.
 * 4. Persists summary to PostgreSQL and full DAG snapshot to MongoDB.
 */
@Service
public class TechTreeScanOrchestrator {

    private final RepoScannerEngine scannerEngine;
    private final XpCalculationEngine xpCalculationEngine;
    private final BossQuestGenerator bossQuestGenerator;
    private final SkillTreeCatalog catalog;
    private final TechTreePersistencePort persistencePort;
    private final GitHubOAuthSessionStore oauthSessionStore;
    private final ScannerProperties scannerProperties;
    private final Clock clock;

    public TechTreeScanOrchestrator(
            RepoScannerEngine scannerEngine,
            XpCalculationEngine xpCalculationEngine,
            BossQuestGenerator bossQuestGenerator,
            SkillTreeCatalog catalog,
            TechTreePersistencePort persistencePort,
            GitHubOAuthSessionStore oauthSessionStore,
            ScannerProperties scannerProperties,
            Clock clock) {
        this.scannerEngine = scannerEngine;
        this.xpCalculationEngine = xpCalculationEngine;
        this.bossQuestGenerator = bossQuestGenerator;
        this.catalog = catalog;
        this.persistencePort = persistencePort;
        this.oauthSessionStore = oauthSessionStore;
        this.scannerProperties = scannerProperties;
        this.clock = clock;
    }

    public TechTreeSnapshot scanAndPersist(GitHubUsername targetUsername, AuthenticatedUser optionalCaller) {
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

        return persistencePort.save(snapshot);
    }

    public Optional<TechTreeSnapshot> findLatestSnapshot(GitHubUsername targetUsername) {
        return persistencePort.findLatestByCanonicalUsername(targetUsername.canonical());
    }
}
