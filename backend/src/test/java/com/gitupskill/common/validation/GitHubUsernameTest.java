package com.gitupskill.common.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitHubUsernameTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "a",
            "0",
            "torvalds",
            "sahin-oguzhan",
            "  OctoCat-42  ",
            "a12345678901234567890123456789012345678" // 39 chars
    })
    void acceptsValidGitHubUsernames(String input) {
        GitHubUsername parsed = GitHubUsername.parse(input);
        assertThat(parsed.value()).isEqualTo(input.trim());
        assertThat(parsed.canonical()).isEqualTo(input.trim().toLowerCase());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "-leading",
            "trailing-",
            "double--hyphen",
            "under_score",
            "has space",
            "../etc/passwd",
            "user?admin=true",
            "user#fragment",
            "user/repo",
            "user\ninjection",
            "a123456789012345678901234567890123456789" // 40 chars
    })
    void rejectsInvalidGitHubUsernames(String input) {
        assertThat(GitHubUsername.isValid(input.trim())).isFalse();
        assertThatThrownBy(() -> GitHubUsername.parse(input))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNullUsername() {
        assertThatThrownBy(() -> GitHubUsername.parse(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
