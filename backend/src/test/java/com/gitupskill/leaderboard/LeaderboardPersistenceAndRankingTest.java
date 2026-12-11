package com.gitupskill.leaderboard;

import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.persistence.InMemoryGitUpskillPersistenceAdapter;
import com.gitupskill.persistence.LeaderboardEntry;
import com.gitupskill.persistence.LeaderboardPage;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.persistence.PostgresGitUpskillPersistenceAdapter;
import com.gitupskill.persistence.postgres.ScanProfileEntity;
import com.gitupskill.persistence.postgres.ScanProfileJpaRepository;
import com.gitupskill.persistence.postgres.ScanSnapshotJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LeaderboardPersistenceAndRankingTest {

    @Test
    void inMemoryLeaderboard_excludesZeroXpAndAppliesExactTieBreakers() {
        InMemoryGitUpskillPersistenceAdapter adapter = new InMemoryGitUpskillPersistenceAdapter();

        // Zero XP user should never appear
        adapter.save(snapshot("empty-user", 0, 1, CharacterRank.BRONZE, 0, "2026-12-01T10:00:00Z"));

        // Highest XP
        adapter.save(snapshot("top-arch", 6200, 12, CharacterRank.GRAND_ARCHITECT, 20, "2026-12-01T12:00:00Z"));

        // Tie on XP (3000): level DESC wins
        adapter.save(snapshot("tie-level-high", 3000, 8, CharacterRank.PLATINUM, 10, "2026-12-01T12:00:00Z"));
        adapter.save(snapshot("tie-level-low", 3000, 7, CharacterRank.PLATINUM, 14, "2026-12-01T08:00:00Z"));

        // Tie on XP (2000) & level (6): unlockedNodesCount DESC wins
        adapter.save(snapshot("tie-nodes-high", 2000, 6, CharacterRank.GOLD, 12, "2026-12-01T14:00:00Z"));
        adapter.save(snapshot("tie-nodes-low", 2000, 6, CharacterRank.GOLD, 9, "2026-12-01T09:00:00Z"));

        // Tie on XP (1500), level (5), unlockedNodesCount (8): earlier lastScannedAt ASC wins
        adapter.save(snapshot("tie-time-early", 1500, 5, CharacterRank.GOLD, 8, "2026-12-01T08:00:00Z"));
        adapter.save(snapshot("tie-time-late", 1500, 5, CharacterRank.GOLD, 8, "2026-12-01T16:00:00Z"));

        LeaderboardPage page = adapter.findLeaderboard(null, null, 0, 20);

        assertThat(page.totalCount()).isEqualTo(7);
        assertThat(page.hasNext()).isFalse();
        assertThat(page.entries())
                .extracting(LeaderboardEntry::canonicalUsername)
                .containsExactly(
                        "top-arch",
                        "tie-level-high",
                        "tie-level-low",
                        "tie-nodes-high",
                        "tie-nodes-low",
                        "tie-time-early",
                        "tie-time-late");
        assertThat(page.entries())
                .extracting(LeaderboardEntry::rankPosition)
                .containsExactly(1L, 2L, 3L, 4L, 5L, 6L, 7L);

        // Zero XP user has no rank position
        assertThat(adapter.findProfileRankPosition("empty-user")).isEmpty();

        // Global rank position matches exact tie-breaker order
        assertThat(adapter.findProfileRankPosition("tie-time-early"))
                .isPresent()
                .get()
                .extracting(LeaderboardEntry::rankPosition)
                .isEqualTo(6L);
        assertThat(adapter.findProfileRankPosition("tie-time-late"))
                .isPresent()
                .get()
                .extracting(LeaderboardEntry::rankPosition)
                .isEqualTo(7L);
    }

    @Test
    void inMemoryLeaderboard_filtersByRankSearchAndPaginates() {
        InMemoryGitUpskillPersistenceAdapter adapter = new InMemoryGitUpskillPersistenceAdapter();
        adapter.save(snapshot("Alice-Dev", 4200, 9, CharacterRank.DIAMOND, 15, "2026-12-01T10:00:00Z"));
        adapter.save(snapshot("alice-gold", 2100, 6, CharacterRank.GOLD, 9, "2026-12-01T11:00:00Z"));
        adapter.save(snapshot("bob-gold", 1900, 5, CharacterRank.GOLD, 8, "2026-12-01T12:00:00Z"));
        adapter.save(snapshot("charlie-gold", 1800, 5, CharacterRank.GOLD, 7, "2026-12-01T13:00:00Z"));

        LeaderboardPage goldPage0 = adapter.findLeaderboard(CharacterRank.GOLD, null, 0, 2);
        assertThat(goldPage0.totalCount()).isEqualTo(3);
        assertThat(goldPage0.hasNext()).isTrue();
        assertThat(goldPage0.entries())
                .extracting(LeaderboardEntry::canonicalUsername)
                .containsExactly("alice-gold", "bob-gold");
        assertThat(goldPage0.entries())
                .extracting(LeaderboardEntry::rankPosition)
                .containsExactly(1L, 2L);

        LeaderboardPage goldPage1 = adapter.findLeaderboard(CharacterRank.GOLD, null, 1, 2);
        assertThat(goldPage1.totalCount()).isEqualTo(3);
        assertThat(goldPage1.hasNext()).isFalse();
        assertThat(goldPage1.entries())
                .extracting(LeaderboardEntry::canonicalUsername)
                .containsExactly("charlie-gold");
        assertThat(goldPage1.entries())
                .extracting(LeaderboardEntry::rankPosition)
                .containsExactly(3L);

        LeaderboardPage searchAlice = adapter.findLeaderboard(null, "ALICE", 0, 20);
        assertThat(searchAlice.entries())
                .extracting(LeaderboardEntry::canonicalUsername)
                .containsExactly("alice-dev", "alice-gold");
    }

    @Test
    void postgresAdapter_delegatesParameterizedQueriesAndEscapesWildcardsAndComputesGlobalRank() {
        ScanProfileJpaRepository pgRepo = mock(ScanProfileJpaRepository.class);
        ScanSnapshotJpaRepository snapshotRepo = mock(ScanSnapshotJpaRepository.class);
        PostgresGitUpskillPersistenceAdapter adapter = new PostgresGitUpskillPersistenceAdapter(
                pgRepo, snapshotRepo, new ObjectMapper().findAndRegisterModules());

        Instant scannedAt = Instant.parse("2026-12-02T10:00:00Z");
        ScanProfileEntity entity = new ScanProfileEntity(UUID.randomUUID(), "alice_dev", "Alice_Dev", scannedAt);
        entity.updateFromScan("Alice_Dev", 3400, 8, CharacterRank.PLATINUM, 13, 31, 5, "snap-1", scannedAt);

        PageRequest pageable = PageRequest.of(0, 10);
        when(pgRepo.findLeaderboardByRankAndSearch(
                eq(CharacterRank.PLATINUM), eq("%alice\\_dev%"), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(entity), pageable, 1));

        LeaderboardPage page = adapter.findLeaderboard(CharacterRank.PLATINUM, "Alice_Dev", 0, 10);
        assertThat(page.totalCount()).isEqualTo(1);
        assertThat(page.entries()).hasSize(1);
        assertThat(page.entries().get(0).rankPosition()).isEqualTo(1L);
        assertThat(page.entries().get(0).githubUsername()).isEqualTo("Alice_Dev");

        verify(pgRepo).findLeaderboardByRankAndSearch(CharacterRank.PLATINUM, "%alice\\_dev%", pageable);

        when(pgRepo.findByCanonicalUsername("alice_dev")).thenReturn(Optional.of(entity));
        when(pgRepo.countProfilesAhead(3400, 8, 13, scannedAt, "alice_dev")).thenReturn(4L);

        Optional<LeaderboardEntry> myRank = adapter.findProfileRankPosition("Alice_Dev");
        assertThat(myRank).isPresent();
        assertThat(myRank.get().rankPosition()).isEqualTo(5L);
        assertThat(myRank.get().scannedReposCount()).isEqualTo(5);
    }

    private GitUpskillSnapshot snapshot(
            String username,
            int totalXp,
            int level,
            CharacterRank rank,
            int unlockedCount,
            String scannedAtIso) {
        return new GitUpskillSnapshot(
                "snap-" + username,
                username,
                username.toLowerCase(),
                Instant.parse(scannedAtIso),
                totalXp,
                level,
                0,
                totalXp + 500,
                50,
                rank,
                unlockedCount,
                31,
                List.of("repo-a", "repo-b"),
                List.of(),
                List.of(),
                List.of());
    }
}
