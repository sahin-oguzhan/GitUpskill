package com.gitupskill.persistence.postgres;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Stores the latest full GitUpskill DAG snapshot JSON per GitHub user in PostgreSQL.
 * Keyed by canonical_username so re-scans update in place without accumulating historical rows.
 */
@Entity
@Table(name = "tech_tree_snapshots")
public class ScanSnapshotEntity {

    @Id
    @Column(name = "canonical_username", nullable = false, updatable = false, length = 39)
    private String canonicalUsername;

    @Column(name = "snapshot_id", nullable = false, length = 64)
    private String snapshotId;

    @Column(name = "scanned_at", nullable = false)
    private Instant scannedAt;

    @Column(name = "snapshot_json", nullable = false, columnDefinition = "TEXT")
    private String snapshotJson;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ScanSnapshotEntity() {
    }

    public ScanSnapshotEntity(
            String canonicalUsername,
            String snapshotId,
            Instant scannedAt,
            String snapshotJson) {
        this.canonicalUsername = canonicalUsername;
        this.snapshotId = snapshotId;
        this.scannedAt = scannedAt;
        this.snapshotJson = snapshotJson;
        this.updatedAt = scannedAt;
    }

    public void updateFromScan(String snapshotId, Instant scannedAt, String snapshotJson) {
        this.snapshotId = snapshotId;
        this.scannedAt = scannedAt;
        this.snapshotJson = snapshotJson;
        this.updatedAt = scannedAt;
    }

    public String getCanonicalUsername() {
        return canonicalUsername;
    }

    public String getSnapshotId() {
        return snapshotId;
    }

    public Instant getScannedAt() {
        return scannedAt;
    }

    public String getSnapshotJson() {
        return snapshotJson;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
