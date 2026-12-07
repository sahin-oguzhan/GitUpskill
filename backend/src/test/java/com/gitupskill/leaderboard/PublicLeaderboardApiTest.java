package com.gitupskill.leaderboard;

import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.GitUpskillSnapshot;
import com.gitupskill.persistence.InMemoryGitUpskillPersistenceAdapter;
import com.gitupskill.persistence.GitUpskillPersistencePort;
import com.gitupskill.security.ratelimit.RateLimitStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PublicLeaderboardApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GitUpskillPersistencePort persistencePort;

    @Autowired
    private RateLimitStore rateLimitStore;

    @BeforeEach
    void setup() {
        rateLimitStore.clear();
        if (persistencePort instanceof InMemoryGitUpskillPersistenceAdapter mem) {
            mem.clear();
        }

        // Seed diverse profiles including tie-breakers and a 0-XP profile
        persistencePort.save(snapshot("empty-shell", 0, 1, CharacterRank.BRONZE, 0, "2026-12-01T08:00:00Z", 1));
        persistencePort.save(snapshot("GrandMaster", 7200, 12, CharacterRank.GRAND_ARCHITECT, 22, "2026-12-01T09:00:00Z", 8));
        persistencePort.save(snapshot("DiamondOne", 4600, 10, CharacterRank.DIAMOND, 16, "2026-12-01T10:00:00Z", 6));
        persistencePort.save(snapshot("GoldAlpha", 2200, 6, CharacterRank.GOLD, 10, "2026-12-01T10:00:00Z", 4));
        persistencePort.save(snapshot("GoldBeta", 2200, 6, CharacterRank.GOLD, 10, "2026-12-01T14:00:00Z", 3));
        persistencePort.save(snapshot("BronzeDev", 550, 2, CharacterRank.BRONZE, 3, "2026-12-01T15:00:00Z", 2));
    }

    @Test
    void getLeaderboard_returnsSortedRankedProfilesExcludingZeroXp() throws Exception {
        mockMvc.perform(get("/api/v1/public/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-RateLimit-Limit"))
                .andExpect(jsonPath("$.totalCount").value(5))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.myEntry").value(nullValue()))
                .andExpect(jsonPath("$.entries", hasSize(5)))
                .andExpect(jsonPath("$.entries[0].rankPosition").value(1))
                .andExpect(jsonPath("$.entries[0].githubUsername").value("GrandMaster"))
                .andExpect(jsonPath("$.entries[0].characterRank.code").value("GRAND_ARCHITECT"))
                .andExpect(jsonPath("$.entries[2].githubUsername").value("GoldAlpha"))
                .andExpect(jsonPath("$.entries[3].githubUsername").value("GoldBeta"))
                .andExpect(jsonPath("$.entries[4].githubUsername").value("BronzeDev"));
    }

    @Test
    void getLeaderboard_supportsRankFilterSearchPaginationAndGlobalMeEntry() throws Exception {
        // Filter by GOLD, search "gold", paginate size=1, and request global rank for BronzeDev (who is #5 globally)
        mockMvc.perform(get("/api/v1/public/leaderboard")
                        .param("rank", "GOLD")
                        .param("q", "@gold")
                        .param("page", "0")
                        .param("size", "1")
                        .param("me", "BronzeDev"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(2))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.entries", hasSize(1)))
                .andExpect(jsonPath("$.entries[0].githubUsername").value("GoldAlpha"))
                .andExpect(jsonPath("$.myEntry.rankPosition").value(5))
                .andExpect(jsonPath("$.myEntry.githubUsername").value("BronzeDev"))
                .andExpect(jsonPath("$.myEntry.totalXp").value(550));
    }

    @Test
    void getLeaderboard_clampsSizeIntoRange1To50AndAcceptsAllRank() throws Exception {
        mockMvc.perform(get("/api/v1/public/leaderboard")
                        .param("rank", "ALL")
                        .param("size", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.entries", hasSize(5)));

        mockMvc.perform(get("/api/v1/public/leaderboard")
                        .param("size", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.entries", hasSize(1)))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    void getLeaderboard_rejectsInvalidQueryParametersWith400() throws Exception {
        mockMvc.perform(get("/api/v1/public/leaderboard").param("rank", "CHALLENGER"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Request"));

        mockMvc.perform(get("/api/v1/public/leaderboard").param("q", "bad;DROP TABLE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Request"));

        mockMvc.perform(get("/api/v1/public/leaderboard").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Request"));

        mockMvc.perform(get("/api/v1/public/leaderboard").param("me", "-invalid-user-"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Request"));
    }

    private GitUpskillSnapshot snapshot(
            String username,
            int totalXp,
            int level,
            CharacterRank rank,
            int unlockedNodes,
            String scannedAtIso,
            int repoCount) {
        List<String> repos = java.util.stream.IntStream.range(0, repoCount)
                .mapToObj(i -> "repo-" + i)
                .toList();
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
                unlockedNodes,
                31,
                repos,
                List.of(),
                List.of(),
                List.of());
    }
}
