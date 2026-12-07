package com.gitupskill.storage;

import com.gitupskill.common.validation.GitHubUsername;

public interface CardStorageService {

    PresignedUrlResult createPresignedUpload(
            GitHubUsername username,
            String snapshotId,
            CardAssetFormat format,
            long contentLengthBytes);

    PresignedUrlResult createPresignedDownload(
            GitHubUsername username,
            String snapshotId,
            CardAssetFormat format);

    String storeRenderedCard(
            GitHubUsername username,
            String snapshotId,
            CardAssetFormat format,
            byte[] content);

    final class CardAssetNotFoundException extends RuntimeException {
        public CardAssetNotFoundException(String objectKey) {
            super("Card asset not found for key: " + objectKey);
        }
    }

    final class CardStorageException extends RuntimeException {
        public CardStorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
