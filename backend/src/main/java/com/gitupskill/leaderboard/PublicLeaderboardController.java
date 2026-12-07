package com.gitupskill.leaderboard;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.domain.CharacterRank;
import com.gitupskill.persistence.LeaderboardPage;
import com.gitupskill.persistence.GitUpskillPersistencePort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Public zero-login GitUpskill Leaderboard endpoint.
 * Covered by /api/v1/public/** permitAll + caller rate limiting.
 */
@RestController
@RequestMapping("/api/v1/public/leaderboard")
public class PublicLeaderboardController {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;
    private static final int MIN_SIZE = 1;
    private static final int MAX_SIZE = 50;
    private static final Pattern SAFE_SEARCH_PATTERN = Pattern.compile("^[A-Za-z0-9-]{1,39}$");

    private final GitUpskillPersistencePort persistencePort;

    public PublicLeaderboardController(GitUpskillPersistencePort persistencePort) {
        this.persistencePort = persistencePort;
    }

    @GetMapping
    public ResponseEntity<LeaderboardResponse> getLeaderboard(
            @RequestParam(name = "rank", required = false) String rawRank,
            @RequestParam(name = "q", required = false) String rawSearch,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "me", required = false) String rawMe) {

        if (page < DEFAULT_PAGE) {
            throw new IllegalArgumentException("Page index must be >= 0.");
        }

        int clampedSize = Math.max(MIN_SIZE, Math.min(MAX_SIZE, size));
        CharacterRank rankFilter = parseRankFilter(rawRank);
        String validatedSearch = validateSearch(rawSearch);
        GitHubUsername validatedMe = parseOptionalMe(rawMe);

        LeaderboardPage result = persistencePort.findLeaderboard(rankFilter, validatedSearch, page, clampedSize);

        List<LeaderboardEntryResponse> entries = result.entries().stream()
                .map(LeaderboardEntryResponse::fromDomain)
                .toList();

        LeaderboardEntryResponse myEntry = validatedMe == null
                ? null
                : persistencePort.findProfileRankPosition(validatedMe.canonical())
                        .map(LeaderboardEntryResponse::fromDomain)
                        .orElse(null);

        return ResponseEntity.ok(new LeaderboardResponse(
                entries,
                result.totalCount(),
                result.page(),
                result.size(),
                result.hasNext(),
                myEntry));
    }

    private CharacterRank parseRankFilter(String rawRank) {
        if (rawRank == null || rawRank.isBlank()) {
            return null;
        }
        String normalized = rawRank.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        if ("ALL".equals(normalized)) {
            return null;
        }
        try {
            return CharacterRank.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported rank filter.");
        }
    }

    private String validateSearch(String rawSearch) {
        if (rawSearch == null || rawSearch.isBlank()) {
            return null;
        }
        String trimmed = rawSearch.trim();
        if (trimmed.startsWith("@")) {
            trimmed = trimmed.substring(1).trim();
        }
        if (trimmed.isEmpty()) {
            return null;
        }
        if (!SAFE_SEARCH_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Search query must be 1-39 GitHub username characters.");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    private GitHubUsername parseOptionalMe(String rawMe) {
        if (rawMe == null || rawMe.isBlank()) {
            return null;
        }
        String trimmed = rawMe.trim();
        if (trimmed.startsWith("@")) {
            trimmed = trimmed.substring(1).trim();
        }
        if (trimmed.isEmpty()) {
            return null;
        }
        return GitHubUsername.parse(trimmed);
    }
}
