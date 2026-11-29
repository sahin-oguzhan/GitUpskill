package com.techtree.storage.api;

import com.techtree.common.validation.ValidGitHubUsername;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record PresignCardUploadRequest(
        @ValidGitHubUsername
        String githubUsername,
        @NotBlank
        String snapshotId,
        @NotBlank
        String contentType,
        @Positive
        long contentLengthBytes) {
}
