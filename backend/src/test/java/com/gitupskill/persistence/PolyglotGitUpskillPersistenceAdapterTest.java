package com.gitupskill.persistence;

import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.persistence.mongo.GitUpskillSnapshotDocument;
import com.gitupskill.persistence.mongo.GitUpskillSnapshotMongoRepository;
import com.gitupskill.persistence.postgres.ScanProfileEntity;
import com.gitupskill.persistence.postgres.ScanProfileJpaRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PolyglotGitUpskillPersistenceAdapterTest {

    @Test
    void savesSnapshotToMongoAndUpsertsProfileInPostgres() {
        ScanProfileJpaRepository pgRepo = mock(ScanProfileJpaRepository.class);
        GitUpskillSnapshotMongoRepository mongoRepo = mock(GitUpskillSnapshotMongoRepository.class);
        PolyglotGitUpskillPersistenceAdapter adapter = new PolyglotGitUpskillPersistenceAdapter(pgRepo, mongoRepo);

        GitUpskillSnapshot snapshot = new GitUpskillSnapshot(
                "snap-1", "OctoCat", "octocat", Instant.parse("2026-11-29T16:00:00Z"),
                6100, 11, 5850, 6930, 23, CharacterRank.GRAND_ARCHITECT,
                16, 18, List.of("repo-1", "repo-2"), List.of(), List.of(), List.of());

        when(mongoRepo.save(any(GitUpskillSnapshotDocument.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(pgRepo.findByCanonicalUsername("octocat")).thenReturn(Optional.empty());
        when(pgRepo.save(any(ScanProfileEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        GitUpskillSnapshot saved = adapter.save(snapshot);
        assertThat(saved.snapshotId()).isEqualTo("snap-1");
        assertThat(saved.characterRank()).isEqualTo(CharacterRank.GRAND_ARCHITECT);

        ArgumentCaptor<ScanProfileEntity> entityCaptor = ArgumentCaptor.forClass(ScanProfileEntity.class);
        verify(pgRepo).save(entityCaptor.capture());
        ScanProfileEntity storedProfile = entityCaptor.getValue();
        assertThat(storedProfile.getCanonicalUsername()).isEqualTo("octocat");
        assertThat(storedProfile.getTotalXp()).isEqualTo(6100);
        assertThat(storedProfile.getLevel()).isEqualTo(11);
        assertThat(storedProfile.getCharacterRank()).isEqualTo(CharacterRank.GRAND_ARCHITECT);
        assertThat(storedProfile.getLatestSnapshotId()).isEqualTo("snap-1");
        assertThat(storedProfile.getScannedReposCount()).isEqualTo(2);

        // Verify read path resolves latestSnapshotId from Postgres -> Mongo
        ScanProfileEntity existing = new ScanProfileEntity(
                UUID.randomUUID(), "octocat", "OctoCat", Instant.parse("2026-11-29T16:00:00Z"));
        existing.updateFromScan("OctoCat", 6100, 11, CharacterRank.GRAND_ARCHITECT,
                16, 18, 2, "snap-1", Instant.parse("2026-11-29T16:00:00Z"));

        when(pgRepo.findByCanonicalUsername("octocat")).thenReturn(Optional.of(existing));
        when(mongoRepo.findById("snap-1")).thenReturn(Optional.of(GitUpskillSnapshotDocument.fromDomain(snapshot)));

        Optional<GitUpskillSnapshot> loaded = adapter.findLatestByCanonicalUsername("octocat");
        assertThat(loaded).isPresent();
        assertThat(loaded.get().snapshotId()).isEqualTo("snap-1");
    }
}
