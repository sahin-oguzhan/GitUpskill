package com.techtree.persistence;

import java.util.List;

/**
 * Paginated slice of leaderboard rankings.
 */
public record LeaderboardPage(
        List<LeaderboardEntry> entries,
        long totalCount,
        int page,
        int size,
        boolean hasNext) {
}
