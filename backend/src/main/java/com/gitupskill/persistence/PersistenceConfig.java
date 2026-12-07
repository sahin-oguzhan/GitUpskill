package com.gitupskill.persistence;

import com.gitupskill.persistence.mongo.GitUpskillSnapshotMongoRepository;
import com.gitupskill.persistence.postgres.ScanProfileJpaRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PersistenceConfig {

    @Bean
    GitUpskillPersistencePort gitUpskillPersistencePort(
            ObjectProvider<ScanProfileJpaRepository> profileRepositoryProvider,
            ObjectProvider<GitUpskillSnapshotMongoRepository> snapshotRepositoryProvider) {
        ScanProfileJpaRepository pgRepo = profileRepositoryProvider.getIfAvailable();
        GitUpskillSnapshotMongoRepository mongoRepo = snapshotRepositoryProvider.getIfAvailable();
        if (pgRepo != null && mongoRepo != null) {
            return new PolyglotGitUpskillPersistenceAdapter(pgRepo, mongoRepo);
        }
        return new InMemoryGitUpskillPersistenceAdapter();
    }
}
