package com.gitupskill.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.persistence.postgres.ScanProfileEntity;
import com.gitupskill.persistence.postgres.ScanProfileJpaRepository;
import com.gitupskill.persistence.postgres.ScanSnapshotEntity;
import com.gitupskill.persistence.postgres.ScanSnapshotJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * PostgreSQL-only persistence adapter:
 * - Upserts the latest full DAG snapshot JSON per user in tech_tree_snapshots (1 row per user).
 * - Upserts indexed leaderboard summary stats in scan_profiles within the same ACID transaction.
 * - Serves ranked leaderboard queries directly from scan_profiles.
 */
public class PostgresGitUpskillPersistenceAdapter implements GitUpskillPersistencePort {

    private final ScanProfileJpaRepository profileRepository;
    private final ScanSnapshotJpaRepository snapshotRepository;
    private final ObjectMapper objectMapper;

    public PostgresGitUpskillPersistenceAdapter(
            ScanProfileJpaRepository profileRepository,
            ScanSnapshotJpaRepository snapshotRepository,
            ObjectMapper objectMapper) {
        this.profileRepository = profileRepository;
        this.snapshotRepository = snapshotRepository;
        this.objectMapper = objectMapper.copy()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Override
    @Transactional
    public GitUpskillSnapshot save(GitUpskillSnapshot snapshot) {
        return save(snapshot, 1);
    }

    @Override
    @Transactional
    public GitUpskillSnapshot save(GitUpskillSnapshot snapshot, int engineVersion) {
        return save(snapshot, engineVersion, true);
    }

    @Override
    @Transactional
    public GitUpskillSnapshot save(GitUpskillSnapshot snapshot, int engineVersion, boolean updateUserScannedAt) {
        String payloadJson = serializeSnapshot(snapshot);

        ScanSnapshotEntity snapshotEntity = snapshotRepository.findById(snapshot.canonicalUsername())
                .map(existing -> {
                    existing.updateFromScan(snapshot.snapshotId(), snapshot.scannedAt(), payloadJson);
                    return existing;
                })
                .orElseGet(() -> new ScanSnapshotEntity(
                        snapshot.canonicalUsername(),
                        snapshot.snapshotId(),
                        snapshot.scannedAt(),
                        payloadJson));
        snapshotRepository.save(snapshotEntity);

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
                snapshot.snapshotId(),
                snapshot.scannedAt(),
                snapshot.breadthScore(),
                snapshot.depthScore(),
                snapshot.publicReposCount(),
                snapshot.totalStars(),
                engineVersion,
                updateUserScannedAt);

        profileRepository.save(profile);
        return snapshot;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GitUpskillSnapshot> findLatestByCanonicalUsername(String canonicalUsername) {
        if (canonicalUsername == null || canonicalUsername.isBlank()) {
            return Optional.empty();
        }
        String canonical = canonicalUsername.trim().toLowerCase(Locale.ROOT);
        return snapshotRepository.findById(canonical)
                .map(entity -> deserializeSnapshot(entity.getSnapshotJson()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Integer> findEngineVersion(String canonicalUsername) {
        if (canonicalUsername == null || canonicalUsername.isBlank()) {
            return Optional.empty();
        }
        String canonical = canonicalUsername.trim().toLowerCase(Locale.ROOT);
        return profileRepository.findByCanonicalUsername(canonical)
                .map(ScanProfileEntity::getEngineVersion);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> findUsernamesNeedingRescan(int targetEngineVersion, Instant staleBefore, int limit) {
        int safeLimit = Math.max(1, Math.min(100, limit));
        return profileRepository.findUsernamesNeedingRescan(
                targetEngineVersion,
                staleBefore,
                PageRequest.of(0, safeLimit));
    }

    @Override
    @Transactional(readOnly = true)
    public LeaderboardPage findLeaderboard(
            CharacterRank optionalRankFilter,
            String optionalSearch,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(50, size));
        PageRequest pageable = PageRequest.of(safePage, safeSize);

        String normalizedSearch = normalizeSearch(optionalSearch);
        Page<ScanProfileEntity> resultPage;
        if (optionalRankFilter != null && normalizedSearch != null) {
            resultPage = profileRepository.findLeaderboardByRankAndSearch(
                    optionalRankFilter, toLikePattern(normalizedSearch), pageable);
        } else if (optionalRankFilter != null) {
            resultPage = profileRepository.findLeaderboardByRank(optionalRankFilter, pageable);
        } else if (normalizedSearch != null) {
            resultPage = profileRepository.findLeaderboardBySearch(toLikePattern(normalizedSearch), pageable);
        } else {
            resultPage = profileRepository.findLeaderboardAll(pageable);
        }

        List<ScanProfileEntity> content = resultPage.getContent();
        List<LeaderboardEntry> entries = new ArrayList<>(content.size());
        long baseRank = (long) safePage * safeSize;
        for (int i = 0; i < content.size(); i++) {
            entries.add(toLeaderboardEntry(content.get(i), baseRank + i + 1));
        }

        return new LeaderboardPage(
                List.copyOf(entries),
                resultPage.getTotalElements(),
                safePage,
                safeSize,
                resultPage.hasNext());
    }

    @Override
    @Transactional(readOnly = true)
    public LeaderboardPage findRecentlyScanned(int size) {
        int safeSize = Math.max(1, Math.min(50, size));
        Page<ScanProfileEntity> resultPage = profileRepository.findRecentlyScanned(PageRequest.of(0, safeSize));
        List<ScanProfileEntity> content = resultPage.getContent();
        List<LeaderboardEntry> entries = new ArrayList<>(content.size());
        for (int i = 0; i < content.size(); i++) {
            entries.add(toLeaderboardEntry(content.get(i), i + 1L));
        }

        return new LeaderboardPage(
                List.copyOf(entries),
                resultPage.getTotalElements(),
                0,
                safeSize,
                resultPage.hasNext());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LeaderboardEntry> findProfileRankPosition(String canonicalUsername) {
        if (canonicalUsername == null || canonicalUsername.isBlank()) {
            return Optional.empty();
        }
        String canonical = canonicalUsername.trim().toLowerCase(Locale.ROOT);
        Optional<ScanProfileEntity> found = profileRepository.findByCanonicalUsername(canonical);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        ScanProfileEntity entity = found.get();
        if (entity.getTotalXp() <= 0) {
            return Optional.empty();
        }
        long ahead = profileRepository.countProfilesAhead(
                entity.getTotalXp(),
                entity.getLevel(),
                entity.getUnlockedNodesCount(),
                entity.getLastScannedAt(),
                entity.getCanonicalUsername());
        return Optional.of(toLeaderboardEntry(entity, ahead + 1));
    }

    private String serializeSnapshot(GitUpskillSnapshot snapshot) {
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize GitUpskill snapshot for persistence", ex);
        }
    }

    private GitUpskillSnapshot deserializeSnapshot(String snapshotJson) {
        try {
            return objectMapper.readValue(snapshotJson, GitUpskillSnapshot.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize GitUpskill snapshot from persistence", ex);
        }
    }

    private static LeaderboardEntry toLeaderboardEntry(ScanProfileEntity entity, long rankPosition) {
        return new LeaderboardEntry(
                rankPosition,
                entity.getGithubUsername(),
                entity.getCanonicalUsername(),
                entity.getTotalXp(),
                entity.getLevel(),
                entity.getCharacterRank(),
                entity.getUnlockedNodesCount(),
                entity.getTotalNodesCount(),
                entity.getScannedReposCount(),
                entity.getLastScannedAt(),
                entity.getBreadthScore(),
                entity.getDepthScore(),
                entity.getPublicReposCount() > 0 ? entity.getPublicReposCount() : entity.getScannedReposCount(),
                entity.getTotalStars());
    }

    private static String normalizeSearch(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    private static String toLikePattern(String normalizedSearch) {
        String escaped = normalizedSearch
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
