package com.techtree.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ScanProfileJpaRepository extends JpaRepository<ScanProfileEntity, UUID> {

    Optional<ScanProfileEntity> findByCanonicalUsername(String canonicalUsername);
}
