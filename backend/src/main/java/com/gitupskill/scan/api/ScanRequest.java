package com.gitupskill.scan.api;

import com.gitupskill.common.validation.ValidGitHubUsername;

public record ScanRequest(
        @ValidGitHubUsername
        String githubUsername) {
}
