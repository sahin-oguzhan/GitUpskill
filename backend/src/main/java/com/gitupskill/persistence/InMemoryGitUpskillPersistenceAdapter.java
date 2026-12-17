package com.gitupskill.persistence;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.GitUpskillSnapshot;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Bounded in-memory fallback persistence used only in lightweight unit/MockMvc profiles
 * when PostgreSQL auto-configuration is explicitly excluded.
 */
public class InMemoryGitUpskillPersistenceAdapter implements GitUpskillPersistencePort {

    private static final Comparator<GitUpskillSnapshot> LEADERBOARD_ORDER = Comparator
            .comparingInt(GitUpskillSnapshot::totalXp).reversed()
            .thenComparing(Comparator.comparingInt(GitUpskillSnapshot::level).reversed())
            .thenComparing(Comparator.comparingInt(GitUpskillSnapshot::unlockedNodesCount).reversed())
            .thenComparing(GitUpskillSnapshot::scannedAt)
            .thenComparing(GitUpskillSnapshot::canonicalUsername);

    private static final Comparator<GitUpskillSnapshot> RECENT_SCAN_ORDER = Comparator
            .comparing(GitUpskillSnapshot::scannedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(GitUpskillSnapshot::canonicalUsername);

    private final Cache<String, GitUpskillSnapshot> snapshots = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofHours(2))
            .build();
    private final Cache<String, Integer> engineVersions = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofHours(2))
            .build();
    private final Cache<String, Instant> userScannedAtMap = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofHours(2))
            .build();

    @Override
    public GitUpskillSnapshot save(GitUpskillSnapshot snapshot) {
        return save(snapshot, 1, true);
    }

    @Override
    public GitUpskillSnapshot save(GitUpskillSnapshot snapshot, int engineVersion) {
        return save(snapshot, engineVersion, true);
    }

    @Override
    public GitUpskillSnapshot save(GitUpskillSnapshot snapshot, int engineVersion, boolean updateUserScannedAt) {
        GitUpskillSnapshot previous = snapshots.getIfPresent(snapshot.canonicalUsername());
        snapshots.put(snapshot.canonicalUsername(), snapshot);
        engineVersions.put(snapshot.canonicalUsername(), Math.max(1, engineVersion));
        if (updateUserScannedAt) {
            userScannedAtMap.put(snapshot.canonicalUsername(), snapshot.scannedAt());
        } else if (userScannedAtMap.getIfPresent(snapshot.canonicalUsername()) == null && previous != null && previous.scannedAt() != null) {
            userScannedAtMap.put(snapshot.canonicalUsername(), previous.scannedAt());
        }
        return snapshot;
    }

    @Override
    public Optional<Integer> findEngineVersion(String canonicalUsername) {
        if (canonicalUsername == null || canonicalUsername.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(engineVersions.getIfPresent(canonicalUsername.trim().toLowerCase(Locale.ROOT)));
    }

    @Override
    public List<String> findUsernamesNeedingRescan(int targetEngineVersion, Instant staleBefore, int limit) {
        int safeLimit = Math.max(1, Math.min(100, limit));
        return snapshots.asMap().values().stream()
                .filter(s -> {
                    int version = Optional.ofNullable(engineVersions.getIfPresent(s.canonicalUsername())).orElse(1);
                    boolean outdatedEngine = version < targetEngineVersion;
                    boolean stale = s.scannedAt() != null && staleBefore != null && s.scannedAt().isBefore(staleBefore);
                    return outdatedEngine || stale;
                })
                .sorted(Comparator.comparing(GitUpskillSnapshot::scannedAt, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(GitUpskillSnapshot::canonicalUsername))
                .limit(safeLimit)
                .map(GitUpskillSnapshot::canonicalUsername)
                .toList();
    }

    @Override
    public Optional<GitUpskillSnapshot> findLatestByCanonicalUsername(String canonicalUsername) {
        if (canonicalUsername == null || canonicalUsername.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(snapshots.getIfPresent(canonicalUsername));
    }

    @Override
    public LeaderboardPage findLeaderboard(
            CharacterRank optionalRankFilter,
            String optionalSearch,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(50, size));
        String normalizedSearch = optionalSearch == null || optionalSearch.isBlank()
                ? null
                : optionalSearch.trim().toLowerCase(Locale.ROOT);

        List<GitUpskillSnapshot> filtered = snapshots.asMap().values().stream()
                .filter(s -> s.totalXp() > 0)
                .filter(s -> optionalRankFilter == null || s.characterRank() == optionalRankFilter)
                .filter(s -> normalizedSearch == null || s.canonicalUsername().contains(normalizedSearch))
                .sorted(LEADERBOARD_ORDER)
                .toList();

        long totalCount = filtered.size();
        int fromIndex = safePage * safeSize;
        if (fromIndex >= filtered.size()) {
            return new LeaderboardPage(List.of(), totalCount, safePage, safeSize, false);
        }

        int toIndex = Math.min(filtered.size(), fromIndex + safeSize);
        List<LeaderboardEntry> entries = new ArrayList<>(toIndex - fromIndex);
        for (int i = fromIndex; i < toIndex; i++) {
            entries.add(toLeaderboardEntry(filtered.get(i), (long) i + 1));
        }

        boolean hasNext = toIndex < filtered.size();
        return new LeaderboardPage(List.copyOf(entries), totalCount, safePage, safeSize, hasNext);
    }

    @Override
    public LeaderboardPage findRecentlyScanned(int size) {
        int safeSize = Math.max(1, Math.min(50, size));
        List<GitUpskillSnapshot> sorted = snapshots.asMap().values().stream()
                .filter(s -> s.totalXp() > 0)
                .sorted(Comparator.<GitUpskillSnapshot, Instant>comparing(
                                s -> Optional.ofNullable(userScannedAtMap.getIfPresent(s.canonicalUsername()))
                                        .orElse(s.scannedAt()),
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(GitUpskillSnapshot::canonicalUsername))
                .toList();

        long totalCount = sorted.size();
        int toIndex = Math.min(sorted.size(), safeSize);
        List<LeaderboardEntry> entries = new ArrayList<>(toIndex);
        for (int i = 0; i < toIndex; i++) {
            entries.add(toLeaderboardEntry(sorted.get(i), (long) i + 1));
        }

        boolean hasNext = toIndex < sorted.size();
        return new LeaderboardPage(List.copyOf(entries), totalCount, 0, safeSize, hasNext);
    }

    @Override
    public Optional<LeaderboardEntry> findProfileRankPosition(String canonicalUsername) {
        if (canonicalUsername == null || canonicalUsername.isBlank()) {
            return Optional.empty();
        }
        String canonical = canonicalUsername.trim().toLowerCase(Locale.ROOT);
        GitUpskillSnapshot target = snapshots.getIfPresent(canonical);
        if (target == null || target.totalXp() <= 0) {
            return Optional.empty();
        }

        long ahead = snapshots.asMap().values().stream()
                .filter(s -> s.totalXp() > 0)
                .filter(s -> LEADERBOARD_ORDER.compare(s, target) < 0)
                .count();

        return Optional.of(toLeaderboardEntry(target, ahead + 1));
    }

    public void clear() {
        snapshots.invalidateAll();
    }

    private static LeaderboardEntry toLeaderboardEntry(GitUpskillSnapshot snapshot, long rankPosition) {
        int repoCount = snapshot.scannedRepositories() == null ? 0 : snapshot.scannedRepositories().size();
        return new LeaderboardEntry(
                rankPosition,
                snapshot.githubUsername(),
                snapshot.canonicalUsername(),
                snapshot.totalXp(),
                snapshot.level(),
                snapshot.characterRank(),
                snapshot.unlockedNodesCount(),
                snapshot.totalNodesCount(),
                repoCount,
                snapshot.scannedAt(),
                snapshot.breadthScore(),
                snapshot.depthScore(),
                snapshot.publicReposCount() > 0 ? snapshot.publicReposCount() : repoCount,
                snapshot.totalStars());
    }
}
