package com.gitupskill.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.persistence.postgres.ScanProfileJpaRepository;
import com.gitupskill.persistence.postgres.ScanSnapshotJpaRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PersistenceConfig {

    @Bean
    GitUpskillPersistencePort gitUpskillPersistencePort(
            ObjectProvider<ScanProfileJpaRepository> profileRepositoryProvider,
            ObjectProvider<ScanSnapshotJpaRepository> snapshotRepositoryProvider,
            ObjectMapper objectMapper) {
        ScanProfileJpaRepository profileRepo = profileRepositoryProvider.getIfAvailable();
        ScanSnapshotJpaRepository snapshotRepo = snapshotRepositoryProvider.getIfAvailable();
        if (profileRepo != null && snapshotRepo != null) {
            return new PostgresGitUpskillPersistenceAdapter(profileRepo, snapshotRepo, objectMapper);
        }
        return new InMemoryGitUpskillPersistenceAdapter();
    }
}
