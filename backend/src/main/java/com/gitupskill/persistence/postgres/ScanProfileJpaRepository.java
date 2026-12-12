package com.gitupskill.persistence.postgres;

import com.gitupskill.domain.CharacterRank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ScanProfileJpaRepository extends JpaRepository<ScanProfileEntity, UUID> {

    Optional<ScanProfileEntity> findByCanonicalUsername(String canonicalUsername);

    long deleteByCanonicalUsername(String canonicalUsername);

    @Query("""
            SELECT p FROM ScanProfileEntity p
            WHERE p.totalXp > 0
            ORDER BY p.totalXp DESC, p.level DESC, p.unlockedNodesCount DESC, p.lastScannedAt ASC, p.canonicalUsername ASC
            """)
    Page<ScanProfileEntity> findLeaderboardAll(Pageable pageable);

    @Query("""
            SELECT p FROM ScanProfileEntity p
            WHERE p.totalXp > 0
              AND p.characterRank = :rankFilter
            ORDER BY p.totalXp DESC, p.level DESC, p.unlockedNodesCount DESC, p.lastScannedAt ASC, p.canonicalUsername ASC
            """)
    Page<ScanProfileEntity> findLeaderboardByRank(
            @Param("rankFilter") CharacterRank rankFilter,
            Pageable pageable);

    @Query("""
            SELECT p FROM ScanProfileEntity p
            WHERE p.totalXp > 0
              AND p.canonicalUsername LIKE :searchPattern ESCAPE '\\'
            ORDER BY p.totalXp DESC, p.level DESC, p.unlockedNodesCount DESC, p.lastScannedAt ASC, p.canonicalUsername ASC
            """)
    Page<ScanProfileEntity> findLeaderboardBySearch(
            @Param("searchPattern") String searchPattern,
            Pageable pageable);

    @Query("""
            SELECT p FROM ScanProfileEntity p
            WHERE p.totalXp > 0
              AND p.characterRank = :rankFilter
              AND p.canonicalUsername LIKE :searchPattern ESCAPE '\\'
            ORDER BY p.totalXp DESC, p.level DESC, p.unlockedNodesCount DESC, p.lastScannedAt ASC, p.canonicalUsername ASC
            """)
    Page<ScanProfileEntity> findLeaderboardByRankAndSearch(
            @Param("rankFilter") CharacterRank rankFilter,
            @Param("searchPattern") String searchPattern,
            Pageable pageable);

    @Query("""
            SELECT COUNT(p) FROM ScanProfileEntity p
            WHERE p.totalXp > 0
              AND (
                    p.totalXp > :totalXp
                 OR (p.totalXp = :totalXp AND p.level > :level)
                 OR (p.totalXp = :totalXp AND p.level = :level AND p.unlockedNodesCount > :unlockedNodesCount)
                 OR (p.totalXp = :totalXp AND p.level = :level AND p.unlockedNodesCount = :unlockedNodesCount AND p.lastScannedAt < :lastScannedAt)
                 OR (p.totalXp = :totalXp AND p.level = :level AND p.unlockedNodesCount = :unlockedNodesCount AND p.lastScannedAt = :lastScannedAt AND p.canonicalUsername < :canonicalUsername)
              )
            """)
    long countProfilesAhead(
            @Param("totalXp") int totalXp,
            @Param("level") int level,
            @Param("unlockedNodesCount") int unlockedNodesCount,
            @Param("lastScannedAt") Instant lastScannedAt,
            @Param("canonicalUsername") String canonicalUsername);
}
