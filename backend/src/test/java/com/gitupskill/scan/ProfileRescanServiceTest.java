package com.gitupskill.scan;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.persistence.InMemoryGitUpskillPersistenceAdapter;
import com.gitupskill.scanner.GitHubRepoClient.GitHubUpstreamRateLimitException;
import com.gitupskill.scanner.GitHubRepoClient.GitHubUserNotFoundException;
import com.gitupskill.scanner.ScannerProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProfileRescanServiceTest {

    private InMemoryGitUpskillPersistenceAdapter persistence;
    private ScannerProperties properties;
    private AtomicReference<Instant> currentInstant;
    private Clock clock;

    @Mock
    private GitUpskillScanOrchestrator orchestrator;

    private ProfileRescanService rescanService;

    @BeforeEach
    void setUp() {
        persistence = new InMemoryGitUpskillPersistenceAdapter();
        properties = new ScannerProperties();
        properties.setEngineVersion(2);
        properties.setRescanEnabled(true);
        properties.setRescanStaleDays(7);
        properties.setRescanBatchSize(10);
        properties.setRescanDelayMs(0L);

        currentInstant = new AtomicReference<>(Instant.parse("2026-12-17T12:00:00Z"));
        clock = new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return currentInstant.get();
            }
        };

        rescanService = new ProfileRescanService(
                persistence,
                orchestrator,
                properties,
                clock,
                millis -> {});

        lenient().when(orchestrator.forceRescan(any())).thenAnswer(inv -> {
            GitHubUsername username = inv.getArgument(0);
            GitUpskillSnapshot updated = snapshot(username.canonical(), currentInstant.get());
            persistence.save(updated, properties.getEngineVersion());
            return updated;
        });
    }

    @Test
    void versionUpgradeSweepRescansOnlyOutdatedEngineVersions() {
        persistence.save(snapshot("old-v1-user", currentInstant.get().minus(1, ChronoUnit.DAYS)), 1);
        persistence.save(snapshot("fresh-v2-user", currentInstant.get().minus(3, ChronoUnit.DAYS)), 2);

        ProfileRescanService.RescanBatchResult result = rescanService.runRescanBatch(false);

        assertThat(result.attempted()).isEqualTo(1);
        assertThat(result.succeeded()).isEqualTo(1);
        assertThat(result.rateLimited()).isFalse();

        verify(orchestrator, times(1)).forceRescan(GitHubUsername.parse("old-v1-user"));
        verify(orchestrator, never()).forceRescan(GitHubUsername.parse("fresh-v2-user"));
        assertThat(persistence.findEngineVersion("old-v1-user")).contains(2);
    }

    @Test
    void weeklyRescanRefreshesProfilesOlderThanStaleDays() {
        persistence.save(snapshot("stale-user", currentInstant.get().minus(8, ChronoUnit.DAYS)), 2);
        persistence.save(snapshot("recent-user", currentInstant.get().minus(2, ChronoUnit.DAYS)), 2);

        ProfileRescanService.RescanBatchResult result = rescanService.runRescanBatch(true);

        assertThat(result.attempted()).isEqualTo(1);
        assertThat(result.succeeded()).isEqualTo(1);

        verify(orchestrator, times(1)).forceRescan(GitHubUsername.parse("stale-user"));
        verify(orchestrator, never()).forceRescan(GitHubUsername.parse("recent-user"));
    }

    @Test
    void rateLimitTriggersCircuitBreakerCooldownAndPausesRemainingBatch() {
        properties.setRescanBatchSize(5);
        persistence.save(snapshot("user-a", currentInstant.get().minus(10, ChronoUnit.DAYS)), 1);
        persistence.save(snapshot("user-b", currentInstant.get().minus(9, ChronoUnit.DAYS)), 1);
        persistence.save(snapshot("user-c", currentInstant.get().minus(8, ChronoUnit.DAYS)), 1);

        doThrow(new GitHubUpstreamRateLimitException(
                "rate limited", 429, 120L, "0", false, "user-a"))
                .when(orchestrator).forceRescan(GitHubUsername.parse("user-a"));

        ProfileRescanService.RescanBatchResult first = rescanService.runRescanBatch(false);
        assertThat(first.attempted()).isEqualTo(1);
        assertThat(first.succeeded()).isZero();
        assertThat(first.rateLimited()).isTrue();
        verify(orchestrator, never()).forceRescan(GitHubUsername.parse("user-b"));

        // Within 120s cooldown -> skipped immediately
        currentInstant.set(currentInstant.get().plusSeconds(60));
        ProfileRescanService.RescanBatchResult duringCooldown = rescanService.runRescanBatch(false);
        assertThat(duringCooldown.attempted()).isZero();
        assertThat(duringCooldown.rateLimited()).isTrue();

        // After cooldown expires -> resumes remaining users
        currentInstant.set(currentInstant.get().plusSeconds(65));
        doAnswer(inv -> {
            GitUpskillSnapshot updated = snapshot("user-a", currentInstant.get());
            persistence.save(updated, properties.getEngineVersion());
            return updated;
        }).when(orchestrator).forceRescan(GitHubUsername.parse("user-a"));

        ProfileRescanService.RescanBatchResult resumed = rescanService.runRescanBatch(false);
        assertThat(resumed.attempted()).isEqualTo(3);
        assertThat(resumed.succeeded()).isEqualTo(3);
        assertThat(resumed.rateLimited()).isFalse();
    }

    @Test
    void unavailableUserDoesNotAbortBatch() {
        persistence.save(snapshot("missing-user", currentInstant.get().minus(10, ChronoUnit.DAYS)), 1);
        persistence.save(snapshot("healthy-user", currentInstant.get().minus(9, ChronoUnit.DAYS)), 1);

        doThrow(new GitHubUserNotFoundException("missing-user"))
                .when(orchestrator).forceRescan(GitHubUsername.parse("missing-user"));

        ProfileRescanService.RescanBatchResult result = rescanService.runRescanBatch(false);
        assertThat(result.attempted()).isEqualTo(2);
        assertThat(result.succeeded()).isEqualTo(1);
        assertThat(result.failed()).isEqualTo(1);
        assertThat(result.rateLimited()).isFalse();
    }

    @Test
    void backgroundRescanDoesNotBumpOldProfileAheadOfRealUsersInRecentlyScanned() {
        persistence.save(snapshot("older-user", currentInstant.get().minus(5, ChronoUnit.DAYS)), 1, true);
        persistence.save(snapshot("newer-real-user", currentInstant.get().minus(1, ChronoUnit.HOURS)), 2, true);

        // Simulate background rescan updating older-user at currentInstant (newer than newer-real-user)
        persistence.save(snapshot("older-user", currentInstant.get()), 2, false);

        var recent = persistence.findRecentlyScanned(3);
        assertThat(recent.entries())
                .extracting(com.gitupskill.persistence.LeaderboardEntry::canonicalUsername)
                .containsExactly("newer-real-user", "older-user");
    }

    private static GitUpskillSnapshot snapshot(String username, Instant scannedAt) {
        return new GitUpskillSnapshot(
                "snap-" + username,
                username,
                username,
                scannedAt,
                500,
                2,
                300,
                700,
                50,
                CharacterRank.BRONZE,
                3,
                40,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                20,
                20,
                240,
                200,
                60,
                5,
                10,
                2);
    }
}
