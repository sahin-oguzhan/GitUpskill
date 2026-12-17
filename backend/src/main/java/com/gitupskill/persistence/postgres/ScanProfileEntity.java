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
                        columnList = "character_rank, total_xp DESC"),
                @Index(
                        name = "idx_scan_profiles_last_scanned_at",
                        columnList = "last_scanned_at DESC"),
                @Index(
                        name = "idx_scan_profiles_last_user_scanned_at",
                        columnList = "last_user_scanned_at DESC")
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

    @Column(name = "breadth_score", nullable = false)
    private int breadthScore;

    @Column(name = "depth_score", nullable = false)
    private int depthScore;

    @Column(name = "public_repos_count", nullable = false)
    private int publicReposCount;

    @Column(name = "total_stars", nullable = false)
    private long totalStars;

    @Column(name = "engine_version", nullable = false, columnDefinition = "integer not null default 1")
    private int engineVersion = 1;

    @Column(name = "latest_snapshot_id", nullable = false, length = 64)
    private String latestSnapshotId;

    @Column(name = "last_scanned_at", nullable = false)
    private Instant lastScannedAt;

    @Column(name = "last_user_scanned_at")
    private Instant lastUserScannedAt;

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
        updateFromScan(githubUsername, totalXp, level, characterRank,
                unlockedNodesCount, totalNodesCount, scannedReposCount,
                latestSnapshotId, scannedAt, 0, 0, scannedReposCount, 0L);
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
            Instant scannedAt,
            int breadthScore,
            int depthScore,
            int publicReposCount,
            long totalStars) {
        updateFromScan(githubUsername, totalXp, level, characterRank,
                unlockedNodesCount, totalNodesCount, scannedReposCount,
                latestSnapshotId, scannedAt, breadthScore, depthScore,
                publicReposCount, totalStars, 1);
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
            Instant scannedAt,
            int breadthScore,
            int depthScore,
            int publicReposCount,
            long totalStars,
            int engineVersion) {
        updateFromScan(githubUsername, totalXp, level, characterRank,
                unlockedNodesCount, totalNodesCount, scannedReposCount,
                latestSnapshotId, scannedAt, breadthScore, depthScore,
                publicReposCount, totalStars, engineVersion, true);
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
            Instant scannedAt,
            int breadthScore,
            int depthScore,
            int publicReposCount,
            long totalStars,
            int engineVersion,
            boolean updateUserScannedAt) {
        Instant previousScannedAt = this.lastScannedAt;
        this.githubUsername = githubUsername;
        this.totalXp = totalXp;
        this.level = level;
        this.characterRank = characterRank;
        this.unlockedNodesCount = unlockedNodesCount;
        this.totalNodesCount = totalNodesCount;
        this.scannedReposCount = scannedReposCount;
        this.latestSnapshotId = latestSnapshotId;
        this.lastScannedAt = scannedAt;
        if (updateUserScannedAt) {
            this.lastUserScannedAt = scannedAt;
        } else if (this.lastUserScannedAt == null) {
            this.lastUserScannedAt = previousScannedAt != null ? previousScannedAt : scannedAt;
        }
        this.updatedAt = scannedAt;
        this.breadthScore = breadthScore;
        this.depthScore = depthScore;
        this.publicReposCount = publicReposCount;
        this.totalStars = totalStars;
        this.engineVersion = Math.max(1, engineVersion);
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

    public Instant getLastUserScannedAt() {
        return lastUserScannedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public int getBreadthScore() {
        return breadthScore;
    }

    public int getDepthScore() {
        return depthScore;
    }

    public int getPublicReposCount() {
        return publicReposCount;
    }

    public long getTotalStars() {
        return totalStars;
    }

    public int getEngineVersion() {
        return engineVersion;
    }
}
