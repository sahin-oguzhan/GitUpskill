package com.gitupskill.leaderboard;

import java.util.List;

public record LeaderboardResponse(
        List<LeaderboardEntryResponse> entries,
        long totalCount,
        int page,
        int size,
        boolean hasNext,
        LeaderboardEntryResponse myEntry) {
}
