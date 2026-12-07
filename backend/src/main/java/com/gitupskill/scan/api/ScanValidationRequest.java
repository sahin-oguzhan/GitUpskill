package com.gitupskill.scan.api;

import com.gitupskill.common.validation.ValidGitHubUsername;

/**
 * Strict request contract for public zero-login GitHub username lookup/scan validation.
 * Unexpected fields are rejected by Jackson fail-on-unknown-properties.
 */
public record ScanValidationRequest(
        @ValidGitHubUsername
        String githubUsername) {
}
