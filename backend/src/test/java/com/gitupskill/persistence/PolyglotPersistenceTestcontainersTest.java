package com.gitupskill.persistence;

import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.BossQuest;
import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.EvaluatedSkillNode;
import com.gitupskill.domain.NodeStatus;
import com.gitupskill.domain.SkillCategory;
import com.gitupskill.domain.SkillEdge;
import com.gitupskill.domain.SkillEvidence;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.persistence.mongo.GitUpskillSnapshotMongoRepository;
import com.gitupskill.persistence.postgres.ScanProfileEntity;
import com.gitupskill.persistence.postgres.ScanProfileJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full polyglot integration test verifying PostgreSQL (ScanProfileEntity) and MongoDB
 * (GitUpskillSnapshotDocument) persistence via real Testcontainers when Docker is available.
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration",
        "app.security.jwt.secret=testcontainers-signing-secret-with-more-than-32-bytes"
})
@Testcontainers(disabledWithoutDocker = true)
class PolyglotPersistenceTestcontainersTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @DynamicPropertySource
    static void configureContainers(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
    }

    @Autowired
    private GitUpskillPersistencePort persistencePort;

    @Autowired
    private ScanProfileJpaRepository profileJpaRepository;

    @Autowired
    private GitUpskillSnapshotMongoRepository snapshotMongoRepository;

    @Test
    void persistsProfileToPostgresAndFullDagSnapshotToMongoDb() {
        assertThat(persistencePort).isInstanceOf(PolyglotGitUpskillPersistenceAdapter.class);

        GitUpskillSnapshot initial = new GitUpskillSnapshot(
                UUID.randomUUID().toString(),
                "OctoCat",
                "octocat",
                Instant.parse("2026-11-29T15:00:00Z"),
                1450,
                5,
                1260,
                1800,
                35,
                CharacterRank.GOLD,
                5,
                18,
                List.of("gitupskill-demo"),
                List.of(new EvaluatedSkillNode(
                        "docker", "Docker", SkillCategory.CONTAINERS_ORCHESTRATION, 1,
                        NodeStatus.UNLOCKED, 300, 480, 3, List.of(), "Containers",
                        List.of(new SkillEvidence("gitupskill-demo", "Dockerfile", ArtifactType.DOCKERFILE, 300, "Multi-stage")))),
                List.of(new SkillEdge("docker", "kubernetes")),
                List.of(new BossQuest(
                        "boss-kubernetes", "kubernetes", "Kubernetes", "Deploy the Cluster Hydra",
                        BossQuest.Difficulty.LEGENDARY, 520, "Deploy HPA", "infra/k8s/hpa.yaml",
                        List.of("Add HPA"), true)));

        persistencePort.save(initial);

        Optional<ScanProfileEntity> pgProfile = profileJpaRepository.findByCanonicalUsername("octocat");
        assertThat(pgProfile).isPresent();
        assertThat(pgProfile.get().getLevel()).isEqualTo(5);
        assertThat(pgProfile.get().getCharacterRank()).isEqualTo(CharacterRank.GOLD);
        assertThat(pgProfile.get().getLatestSnapshotId()).isEqualTo(initial.snapshotId());

        assertThat(snapshotMongoRepository.findById(initial.snapshotId())).isPresent();

        Optional<GitUpskillSnapshot> loaded = persistencePort.findLatestByCanonicalUsername("octocat");
        assertThat(loaded).isPresent();
        assertThat(loaded.get().bossQuests()).hasSize(1);
        assertThat(loaded.get().nodes()).hasSize(1);
    }
}
