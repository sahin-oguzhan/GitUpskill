package com.gitupskill.persistence.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface GitUpskillSnapshotMongoRepository extends MongoRepository<GitUpskillSnapshotDocument, String> {

    Optional<GitUpskillSnapshotDocument> findFirstByCanonicalUsernameOrderByScannedAtDesc(String canonicalUsername);
}
