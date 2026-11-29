package com.techtree.scan.api;

import com.techtree.common.validation.ValidGitHubUsername;

public record ScanRequest(
        @ValidGitHubUsername
        String githubUsername) {
}
