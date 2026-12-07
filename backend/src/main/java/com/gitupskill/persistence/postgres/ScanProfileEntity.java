package com.gitupskill.persistence.postgres;

import com.gitupskill.domain.CharacterRank;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "scan_profiles",
        indexes = {
                @Index(
                        name = "idx_scan_profiles_leaderboard",
                        columnList = "total_xp DESC, level DESC, unlocked_nodes_count DESC, last_scanned_at ASC"),
                @Index(
                        name = "idx_scan_profiles_rank_xp",
                        columnList = "character_rank, total_xp DESC")
        })
public class ScanProfileEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "canonical_username", nullable = false, unique = true, length = 39)
    private String canonicalUsername;

    @Column(name = "github_username", nullable = false, length = 39)
    private String githubUsername;

    @Column(name = "total_xp", nullable = false)
    private int totalXp;

    @Column(name = "level", nullable = false)
    private int level;

    @Enumerated(EnumType.STRING)
    @Column(name = "character_rank", nullable = false, length = 32)
    private CharacterRank characterRank;

    @Column(name = "unlocked_nodes_count", nullable = false)
    private int unlockedNodesCount;

    @Column(name = "total_nodes_count", nullable = false)
    private int totalNodesCount;

    @Column(name = "scanned_repos_count", nullable = false)
    private int scannedReposCount;

    @Column(name = "latest_snapshot_id", nullable = false, length = 64)
    private String latestSnapshotId;

    @Column(name = "last_scanned_at", nullable = false)
    private Instant lastScannedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ScanProfileEntity() {
    }

    public ScanProfileEntity(UUID id, String canonicalUsername, String githubUsername, Instant createdAt) {
        this.id = id;
        this.canonicalUsername = canonicalUsername;
        this.githubUsername = githubUsername;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public void updateFromScan(
            String githubUsername,
            int totalXp,
            int level,
            CharacterRank characterRank,
            int unlockedNodesCount,
            int totalNodesCount,
            int scannedReposCount,
            String latestSnapshotId,
            Instant scannedAt) {
        this.githubUsername = githubUsername;
        this.totalXp = totalXp;
        this.level = level;
        this.characterRank = characterRank;
        this.unlockedNodesCount = unlockedNodesCount;
        this.totalNodesCount = totalNodesCount;
        this.scannedReposCount = scannedReposCount;
        this.latestSnapshotId = latestSnapshotId;
        this.lastScannedAt = scannedAt;
        this.updatedAt = scannedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getCanonicalUsername() {
        return canonicalUsername;
    }

    public String getGithubUsername() {
        return githubUsername;
    }

    public int getTotalXp() {
        return totalXp;
    }

    public int getLevel() {
        return level;
    }

    public CharacterRank getCharacterRank() {
        return characterRank;
    }

    public int getUnlockedNodesCount() {
        return unlockedNodesCount;
    }

    public int getTotalNodesCount() {
        return totalNodesCount;
    }

    public int getScannedReposCount() {
        return scannedReposCount;
    }

    public String getLatestSnapshotId() {
        return latestSnapshotId;
    }

    public Instant getLastScannedAt() {
        return lastScannedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
