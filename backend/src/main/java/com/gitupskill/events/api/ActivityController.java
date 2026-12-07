package com.gitupskill.events.api;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.common.validation.ValidGitHubUsername;
import com.gitupskill.events.ActivityEntry;
import com.gitupskill.events.ActivityFeedService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/v1/public/github")
public class ActivityController {

    private final ActivityFeedService activityFeedService;

    public ActivityController(ActivityFeedService activityFeedService) {
        this.activityFeedService = activityFeedService;
    }

    @GetMapping("/{githubUsername}/activity")
    public ResponseEntity<ActivityFeedResponse> getActivityFeed(
            @PathVariable("githubUsername") @ValidGitHubUsername String rawUsername) {
        GitHubUsername parsed = GitHubUsername.parse(rawUsername);
        List<ActivityEntry> entries = activityFeedService.getRecentActivity(parsed.canonical());
        return ResponseEntity.ok(new ActivityFeedResponse(parsed.value(), parsed.canonical(), entries));
    }

    public record ActivityFeedResponse(
            String githubUsername,
            String canonicalUsername,
            List<ActivityEntry> entries) {
    }
}
