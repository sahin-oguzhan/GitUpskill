package com.gitupskill.persistence;

import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.GitUpskillSnapshot;

import java.util.Optional;

public interface GitUpskillPersistencePort {

    GitUpskillSnapshot save(GitUpskillSnapshot snapshot);

    Optional<GitUpskillSnapshot> findLatestByCanonicalUsername(String canonicalUsername);

    LeaderboardPage findLeaderboard(
            CharacterRank optionalRankFilter,
            String optionalSearch,
            int page,
            int size);

    Optional<LeaderboardEntry> findProfileRankPosition(String canonicalUsername);
}
