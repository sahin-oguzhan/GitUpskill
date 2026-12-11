package com.gitupskill.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.persistence.postgres.ScanProfileEntity;
import com.gitupskill.persistence.postgres.ScanProfileJpaRepository;
import com.gitupskill.persistence.postgres.ScanSnapshotEntity;
import com.gitupskill.persistence.postgres.ScanSnapshotJpaRepository;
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

class PostgresGitUpskillPersistenceAdapterTest {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void savesSnapshotAndUpsertsProfileInPostgresAndReadsBack() {
        ScanProfileJpaRepository profileRepo = mock(ScanProfileJpaRepository.class);
        ScanSnapshotJpaRepository snapshotRepo = mock(ScanSnapshotJpaRepository.class);
        PostgresGitUpskillPersistenceAdapter adapter = new PostgresGitUpskillPersistenceAdapter(
                profileRepo, snapshotRepo, objectMapper);

        GitUpskillSnapshot snapshot = new GitUpskillSnapshot(
                "snap-1", "OctoCat", "octocat", Instant.parse("2026-11-29T16:00:00Z"),
                6100, 11, 5850, 6930, 23, CharacterRank.GRAND_ARCHITECT,
                16, 18, List.of("repo-1", "repo-2"), List.of(), List.of(), List.of());

        when(snapshotRepo.findById("octocat")).thenReturn(Optional.empty());
        when(snapshotRepo.save(any(ScanSnapshotEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(profileRepo.findByCanonicalUsername("octocat")).thenReturn(Optional.empty());
        when(profileRepo.save(any(ScanProfileEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        GitUpskillSnapshot saved = adapter.save(snapshot);
        assertThat(saved.snapshotId()).isEqualTo("snap-1");
        assertThat(saved.characterRank()).isEqualTo(CharacterRank.GRAND_ARCHITECT);

        ArgumentCaptor<ScanSnapshotEntity> snapshotCaptor = ArgumentCaptor.forClass(ScanSnapshotEntity.class);
        verify(snapshotRepo).save(snapshotCaptor.capture());
        ScanSnapshotEntity storedSnapshot = snapshotCaptor.getValue();
        assertThat(storedSnapshot.getCanonicalUsername()).isEqualTo("octocat");
        assertThat(storedSnapshot.getSnapshotId()).isEqualTo("snap-1");

        ArgumentCaptor<ScanProfileEntity> profileCaptor = ArgumentCaptor.forClass(ScanProfileEntity.class);
        verify(profileRepo).save(profileCaptor.capture());
        ScanProfileEntity storedProfile = profileCaptor.getValue();
        assertThat(storedProfile.getCanonicalUsername()).isEqualTo("octocat");
        assertThat(storedProfile.getTotalXp()).isEqualTo(6100);
        assertThat(storedProfile.getLevel()).isEqualTo(11);
        assertThat(storedProfile.getCharacterRank()).isEqualTo(CharacterRank.GRAND_ARCHITECT);
        assertThat(storedProfile.getLatestSnapshotId()).isEqualTo("snap-1");
        assertThat(storedProfile.getScannedReposCount()).isEqualTo(2);

        when(snapshotRepo.findById("octocat")).thenReturn(Optional.of(storedSnapshot));

        Optional<GitUpskillSnapshot> loaded = adapter.findLatestByCanonicalUsername("OctoCat");
        assertThat(loaded).isPresent();
        assertThat(loaded.get().snapshotId()).isEqualTo("snap-1");
        assertThat(loaded.get().totalXp()).isEqualTo(6100);
    }

    @Test
    void updatesExistingSnapshotRowInPlaceOnRescan() {
        ScanProfileJpaRepository profileRepo = mock(ScanProfileJpaRepository.class);
        ScanSnapshotJpaRepository snapshotRepo = mock(ScanSnapshotJpaRepository.class);
        PostgresGitUpskillPersistenceAdapter adapter = new PostgresGitUpskillPersistenceAdapter(
                profileRepo, snapshotRepo, objectMapper);

        ScanSnapshotEntity existingSnapshot = new ScanSnapshotEntity(
                "octocat", "snap-old", Instant.parse("2026-11-28T10:00:00Z"), "{}");
        ScanProfileEntity existingProfile = new ScanProfileEntity(
                UUID.randomUUID(), "octocat", "OctoCat", Instant.parse("2026-11-28T10:00:00Z"));

        GitUpskillSnapshot updated = new GitUpskillSnapshot(
                "snap-new", "OctoCat", "octocat", Instant.parse("2026-11-30T12:00:00Z"),
                7200, 12, 6930, 8100, 23, CharacterRank.GRAND_ARCHITECT,
                18, 18, List.of("repo-1", "repo-2", "repo-3"), List.of(), List.of(), List.of());

        when(snapshotRepo.findById("octocat")).thenReturn(Optional.of(existingSnapshot));
        when(snapshotRepo.save(any(ScanSnapshotEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(profileRepo.findByCanonicalUsername("octocat")).thenReturn(Optional.of(existingProfile));
        when(profileRepo.save(any(ScanProfileEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        adapter.save(updated);

        assertThat(existingSnapshot.getSnapshotId()).isEqualTo("snap-new");
        assertThat(existingSnapshot.getScannedAt()).isEqualTo(Instant.parse("2026-11-30T12:00:00Z"));
        assertThat(existingProfile.getLatestSnapshotId()).isEqualTo("snap-new");
        assertThat(existingProfile.getTotalXp()).isEqualTo(7200);
    }
}
