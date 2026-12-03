package com.techtree.persistence;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.techtree.domain.CharacterRank;
import com.techtree.domain.TechTreeSnapshot;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Bounded in-memory fallback persistence used only in lightweight unit/MockMvc profiles
 * when PostgreSQL/MongoDB auto-configuration is explicitly excluded.
 */
public class InMemoryTechTreePersistenceAdapter implements TechTreePersistencePort {

    private static final Comparator<TechTreeSnapshot> LEADERBOARD_ORDER = Comparator
            .comparingInt(TechTreeSnapshot::totalXp).reversed()
            .thenComparing(Comparator.comparingInt(TechTreeSnapshot::level).reversed())
            .thenComparing(Comparator.comparingInt(TechTreeSnapshot::unlockedNodesCount).reversed())
            .thenComparing(TechTreeSnapshot::scannedAt)
            .thenComparing(TechTreeSnapshot::canonicalUsername);

    private final Cache<String, TechTreeSnapshot> snapshots = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofHours(2))
            .build();

    @Override
    public TechTreeSnapshot save(TechTreeSnapshot snapshot) {
        snapshots.put(snapshot.canonicalUsername(), snapshot);
        return snapshot;
    }

    @Override
    public Optional<TechTreeSnapshot> findLatestByCanonicalUsername(String canonicalUsername) {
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

        List<TechTreeSnapshot> filtered = snapshots.asMap().values().stream()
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
    public Optional<LeaderboardEntry> findProfileRankPosition(String canonicalUsername) {
        if (canonicalUsername == null || canonicalUsername.isBlank()) {
            return Optional.empty();
        }
        String canonical = canonicalUsername.trim().toLowerCase(Locale.ROOT);
        TechTreeSnapshot target = snapshots.getIfPresent(canonical);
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

    private static LeaderboardEntry toLeaderboardEntry(TechTreeSnapshot snapshot, long rankPosition) {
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
                snapshot.scannedAt());
    }
}
