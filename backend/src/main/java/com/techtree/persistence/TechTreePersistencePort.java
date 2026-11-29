package com.techtree.persistence;

import com.techtree.domain.TechTreeSnapshot;

import java.util.Optional;

public interface TechTreePersistencePort {

    TechTreeSnapshot save(TechTreeSnapshot snapshot);

    Optional<TechTreeSnapshot> findLatestByCanonicalUsername(String canonicalUsername);
}
