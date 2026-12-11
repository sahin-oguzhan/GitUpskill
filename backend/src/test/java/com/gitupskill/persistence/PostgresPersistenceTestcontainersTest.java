package com.gitupskill.persistence;

import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.BossQuest;
import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.EvaluatedSkillNode;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.domain.NodeStatus;
import com.gitupskill.domain.SkillCategory;
import com.gitupskill.domain.SkillEdge;
import com.gitupskill.domain.SkillEvidence;
import com.gitupskill.persistence.postgres.ScanProfileEntity;
import com.gitupskill.persistence.postgres.ScanProfileJpaRepository;
import com.gitupskill.persistence.postgres.ScanSnapshotJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full PostgreSQL integration test verifying ScanProfileEntity and ScanSnapshotEntity
 * persistence and in-place UPSERT behavior via Testcontainers when Docker is available.
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration",
        "app.security.jwt.secret=testcontainers-signing-secret-with-more-than-32-bytes"
})
@Testcontainers(disabledWithoutDocker = true)
class PostgresPersistenceTestcontainersTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureContainers(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private GitUpskillPersistencePort persistencePort;

    @Autowired
    private ScanProfileJpaRepository profileJpaRepository;

    @Autowired
    private ScanSnapshotJpaRepository snapshotJpaRepository;

    @Test
    void persistsAndUpsertsProfileAndFullDagSnapshotInPostgres() {
        assertThat(persistencePort).isInstanceOf(PostgresGitUpskillPersistenceAdapter.class);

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

        assertThat(snapshotJpaRepository.findById("octocat")).isPresent();

        Optional<GitUpskillSnapshot> loaded = persistencePort.findLatestByCanonicalUsername("octocat");
        assertThat(loaded).isPresent();
        assertThat(loaded.get().bossQuests()).hasSize(1);
        assertThat(loaded.get().nodes()).hasSize(1);

        // Re-scan should upsert in place so total row count stays 1
        GitUpskillSnapshot rescanned = new GitUpskillSnapshot(
                UUID.randomUUID().toString(),
                "OctoCat",
                "octocat",
                Instant.parse("2026-12-01T15:00:00Z"),
                2100,
                6,
                1800,
                2500,
                42,
                CharacterRank.GOLD,
                7,
                18,
                List.of("gitupskill-demo", "second-repo"),
                loaded.get().nodes(),
                loaded.get().edges(),
                loaded.get().bossQuests());

        persistencePort.save(rescanned);

        assertThat(snapshotJpaRepository.count()).isEqualTo(1L);
        assertThat(profileJpaRepository.count()).isEqualTo(1L);
        assertThat(persistencePort.findLatestByCanonicalUsername("octocat"))
                .isPresent()
                .get()
                .extracting(GitUpskillSnapshot::totalXp)
                .isEqualTo(2100);
    }
}
