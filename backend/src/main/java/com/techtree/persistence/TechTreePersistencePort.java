package com.techtree.persistence;

import com.techtree.domain.CharacterRank;
import com.techtree.domain.TechTreeSnapshot;

import java.util.Optional;

public interface TechTreePersistencePort {

    TechTreeSnapshot save(TechTreeSnapshot snapshot);

    Optional<TechTreeSnapshot> findLatestByCanonicalUsername(String canonicalUsername);

    LeaderboardPage findLeaderboard(
            CharacterRank optionalRankFilter,
            String optionalSearch,
            int page,
            int size);

    Optional<LeaderboardEntry> findProfileRankPosition(String canonicalUsername);
}
