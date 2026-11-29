package com.techtree.persistence;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.techtree.domain.TechTreeSnapshot;

import java.time.Duration;
import java.util.Optional;

/**
 * Bounded in-memory fallback persistence used only in lightweight unit/MockMvc profiles
 * when PostgreSQL/MongoDB auto-configuration is explicitly excluded.
 */
public class InMemoryTechTreePersistenceAdapter implements TechTreePersistencePort {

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

    public void clear() {
        snapshots.invalidateAll();
    }
}
