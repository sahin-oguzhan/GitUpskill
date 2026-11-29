package com.techtree.persistence.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface TechTreeSnapshotMongoRepository extends MongoRepository<TechTreeSnapshotDocument, String> {

    Optional<TechTreeSnapshotDocument> findFirstByCanonicalUsernameOrderByScannedAtDesc(String canonicalUsername);
}
