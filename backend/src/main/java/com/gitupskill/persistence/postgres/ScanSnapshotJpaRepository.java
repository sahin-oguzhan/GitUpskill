package com.gitupskill.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ScanSnapshotJpaRepository extends JpaRepository<ScanSnapshotEntity, String> {
}
