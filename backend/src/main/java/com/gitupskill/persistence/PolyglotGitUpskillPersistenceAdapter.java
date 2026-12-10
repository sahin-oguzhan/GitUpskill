package com.gitupskill.persistence;

import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.persistence.mongo.GitUpskillSnapshotDocument;
import com.gitupskill.persistence.mongo.GitUpskillSnapshotMongoRepository;
import com.gitupskill.persistence.postgres.ScanProfileEntity;
import com.gitupskill.persistence.postgres.ScanProfileJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Polyglot persistence adapter:
 * - Writes full DAG snapshots, evidences, and Boss Quests to MongoDB.
 * - Upserts relational profile summary and XP/rank stats to PostgreSQL.
 * - Serves ranked leaderboard queries directly from PostgreSQL scan_profiles.
 */
public class PolyglotGitUpskillPersistenceAdapter implements GitUpskillPersistencePort {

    private final ScanProfileJpaRepository profileRepository;
    private final GitUpskillSnapshotMongoRepository snapshotRepository;

    public PolyglotGitUpskillPersistenceAdapter(
            ScanProfileJpaRepository profileRepository,
            GitUpskillSnapshotMongoRepository snapshotRepository) {
        this.profileRepository = profileRepository;
        this.snapshotRepository = snapshotRepository;
    }

    @Override
    public GitUpskillSnapshot save(GitUpskillSnapshot snapshot) {
        GitUpskillSnapshotDocument savedDoc = snapshotRepository.save(GitUpskillSnapshotDocument.fromDomain(snapshot));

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
                snapshot.scannedAt(),
                snapshot.breadthScore(),
                snapshot.depthScore(),
                snapshot.publicReposCount(),
                snapshot.totalStars());

        profileRepository.save(profile);
        return savedDoc.toDomain();
    }

    @Override
    public Optional<GitUpskillSnapshot> findLatestByCanonicalUsername(String canonicalUsername) {
        Optional<ScanProfileEntity> profile = profileRepository.findByCanonicalUsername(canonicalUsername);
        if (profile.isPresent()) {
            Optional<GitUpskillSnapshotDocument> byId = snapshotRepository.findById(profile.get().getLatestSnapshotId());
            if (byId.isPresent()) {
                return byId.map(GitUpskillSnapshotDocument::toDomain);
            }
        }
        return snapshotRepository.findFirstByCanonicalUsernameOrderByScannedAtDesc(canonicalUsername)
                .map(GitUpskillSnapshotDocument::toDomain);
    }

    @Override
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
