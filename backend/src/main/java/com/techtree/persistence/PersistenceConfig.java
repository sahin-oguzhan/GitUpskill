package com.techtree.persistence;

import com.techtree.persistence.mongo.TechTreeSnapshotMongoRepository;
import com.techtree.persistence.postgres.ScanProfileJpaRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PersistenceConfig {

    @Bean
    TechTreePersistencePort techTreePersistencePort(
            ObjectProvider<ScanProfileJpaRepository> profileRepositoryProvider,
            ObjectProvider<TechTreeSnapshotMongoRepository> snapshotRepositoryProvider) {
        ScanProfileJpaRepository pgRepo = profileRepositoryProvider.getIfAvailable();
        TechTreeSnapshotMongoRepository mongoRepo = snapshotRepositoryProvider.getIfAvailable();
        if (pgRepo != null && mongoRepo != null) {
            return new PolyglotTechTreePersistenceAdapter(pgRepo, mongoRepo);
        }
        return new InMemoryTechTreePersistenceAdapter();
    }
}
