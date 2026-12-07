package com.gitupskill.storage;

import com.gitupskill.common.validation.GitHubUsername;

import java.util.regex.Pattern;

/**
 * Produces deterministic, path-traversal-proof S3 object keys scoped strictly under cards/.
 */
public final class CardObjectKeyBuilder {

    private static final Pattern SAFE_SNAPSHOT_ID = Pattern.compile("^[A-Za-z0-9-]{8,64}$");

    private CardObjectKeyBuilder() {
    }

    public static String validateSnapshotId(String rawSnapshotId) {
        if (rawSnapshotId == null) {
            throw new IllegalArgumentException("snapshotId is required.");
        }
        String trimmed = rawSnapshotId.trim();
        if (!SAFE_SNAPSHOT_ID.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Invalid snapshotId format.");
        }
        return trimmed;
    }

    public static String buildCardKey(GitHubUsername username, String snapshotId, CardAssetFormat format) {
        String validSnapshotId = validateSnapshotId(snapshotId);
        return "cards/" + username.canonical() + "/" + validSnapshotId + "." + format.extension();
    }
}
