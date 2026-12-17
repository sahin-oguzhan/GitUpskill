package com.gitupskill.persistence;

import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.GitUpskillSnapshot;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface GitUpskillPersistencePort {

    GitUpskillSnapshot save(GitUpskillSnapshot snapshot);

    default GitUpskillSnapshot save(GitUpskillSnapshot snapshot, int engineVersion) {
        return save(snapshot);
    }

    default GitUpskillSnapshot save(GitUpskillSnapshot snapshot, int engineVersion, boolean updateUserScannedAt) {
        return save(snapshot, engineVersion);
    }

    Optional<GitUpskillSnapshot> findLatestByCanonicalUsername(String canonicalUsername);

    default Optional<Integer> findEngineVersion(String canonicalUsername) {
        return Optional.empty();
    }

    default List<String> findUsernamesNeedingRescan(int targetEngineVersion, Instant staleBefore, int limit) {
        return List.of();
    }

    LeaderboardPage findLeaderboard(
            CharacterRank optionalRankFilter,
            String optionalSearch,
            int page,
            int size);

    LeaderboardPage findRecentlyScanned(int size);

    Optional<LeaderboardEntry> findProfileRankPosition(String canonicalUsername);
}
