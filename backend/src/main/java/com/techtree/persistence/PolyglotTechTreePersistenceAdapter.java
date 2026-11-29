package com.techtree.persistence;

import com.techtree.domain.TechTreeSnapshot;
import com.techtree.persistence.mongo.TechTreeSnapshotDocument;
import com.techtree.persistence.mongo.TechTreeSnapshotMongoRepository;
import com.techtree.persistence.postgres.ScanProfileEntity;
import com.techtree.persistence.postgres.ScanProfileJpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Polyglot persistence adapter:
 * - Writes full DAG snapshots, evidences, and Boss Quests to MongoDB.
 * - Upserts relational profile summary and XP/rank stats to PostgreSQL.
 */
public class PolyglotTechTreePersistenceAdapter implements TechTreePersistencePort {

    private final ScanProfileJpaRepository profileRepository;
    private final TechTreeSnapshotMongoRepository snapshotRepository;

    public PolyglotTechTreePersistenceAdapter(
            ScanProfileJpaRepository profileRepository,
            TechTreeSnapshotMongoRepository snapshotRepository) {
        this.profileRepository = profileRepository;
        this.snapshotRepository = snapshotRepository;
    }

    @Override
    public TechTreeSnapshot save(TechTreeSnapshot snapshot) {
        TechTreeSnapshotDocument savedDoc = snapshotRepository.save(TechTreeSnapshotDocument.fromDomain(snapshot));

        ScanProfileEntity profile = profileRepository.findByCanonicalUsername(snapshot.canonicalUsername())
                .orElseGet(() -> new ScanProfileEntity(
                        UUID.randomUUID(),
                        snapshot.canonicalUsername(),
                        snapshot.githubUsername(),
                        snapshot.scannedAt()));

        profile.updateFromScan(
                snapshot.githubUsername(),
                snapshot.totalXp(),
                snapshot.level(),
                snapshot.characterRank(),
                snapshot.unlockedNodesCount(),
                snapshot.totalNodesCount(),
                snapshot.scannedRepositories().size(),
                savedDoc.getId(),
                snapshot.scannedAt());

        profileRepository.save(profile);
        return savedDoc.toDomain();
    }

    @Override
    public Optional<TechTreeSnapshot> findLatestByCanonicalUsername(String canonicalUsername) {
        Optional<ScanProfileEntity> profile = profileRepository.findByCanonicalUsername(canonicalUsername);
        if (profile.isPresent()) {
            Optional<TechTreeSnapshotDocument> byId = snapshotRepository.findById(profile.get().getLatestSnapshotId());
            if (byId.isPresent()) {
                return byId.map(TechTreeSnapshotDocument::toDomain);
            }
        }
        return snapshotRepository.findFirstByCanonicalUsernameOrderByScannedAtDesc(canonicalUsername)
                .map(TechTreeSnapshotDocument::toDomain);
    }
}
