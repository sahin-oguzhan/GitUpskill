package com.gitupskill.common.validation;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Parse-once value object enforcing GitHub's official username syntax:
 * 1-39 characters, alphanumeric or single internal hyphens, no leading/trailing/double hyphens.
 */
public final class GitHubUsername {

    public static final int MAX_LENGTH = 39;

    // Matches 1..39 chars: starts/ends with alphanumeric, single hyphens allowed between alphanumerics.
    private static final Pattern STRICT_PATTERN =
            Pattern.compile("^[a-zA-Z0-9](?:[a-zA-Z0-9]|-(?=[a-zA-Z0-9])){0,38}$");

    private final String value;
    private final String canonical;

    private GitHubUsername(String value) {
        this.value = value;
        this.canonical = value.toLowerCase(Locale.ROOT);
    }

    public static GitHubUsername parse(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("GitHub username is required.");
        }
        String trimmed = raw.trim();
        if (!isValid(trimmed)) {
            throw new IllegalArgumentException(
                    "Invalid GitHub username format. Use 1-39 alphanumeric characters or single hyphens.");
        }
        return new GitHubUsername(trimmed);
    }

    public static boolean isValid(String candidate) {
        if (candidate == null || candidate.isEmpty() || candidate.length() > MAX_LENGTH) {
            return false;
        }
        return STRICT_PATTERN.matcher(candidate).matches();
    }

    public String value() {
        return value;
    }

    public String canonical() {
        return canonical;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof GitHubUsername that)) {
            return false;
        }
        return canonical.equals(that.canonical);
    }

    @Override
    public int hashCode() {
        return Objects.hash(canonical);
    }

    @Override
    public String toString() {
        return value;
    }
}
