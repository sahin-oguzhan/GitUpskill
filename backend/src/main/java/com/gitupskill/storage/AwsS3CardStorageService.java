package com.gitupskill.storage;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.events.CardAssetReadyEvent;
import com.gitupskill.events.DomainEventPublisher;
import com.gitupskill.observability.GitUpskillMetricsService;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * AWS SDK v2 S3 storage service aligned with .agent/rules/aws-s3.md:
 * - Private bucket access only via short-lived SigV4 presigned URLs.
 * - Server-side encryption (SSE-S3 AES256) enforced on uploads.
 * - Never logs presigned URLs (treated as bearer secrets).
 */
@Service
public class AwsS3CardStorageService implements CardStorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final S3StorageProperties properties;
    private final DomainEventPublisher eventPublisher;
    private final GitUpskillMetricsService metricsService;
    private final Clock clock;

    public AwsS3CardStorageService(
            S3Client s3Client,
            S3Presigner s3Presigner,
            S3StorageProperties properties,
            DomainEventPublisher eventPublisher,
            GitUpskillMetricsService metricsService,
            Clock clock) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.properties = properties;
        this.eventPublisher = eventPublisher;
        this.metricsService = metricsService;
        this.clock = clock;
    }

    @Override
    public PresignedUrlResult createPresignedUpload(
            GitHubUsername username,
            String snapshotId,
            CardAssetFormat format,
            long contentLengthBytes) {
        validateSize(contentLengthBytes);
        String key = CardObjectKeyBuilder.buildCardKey(username, snapshotId, format);

        PutObjectRequest.Builder putBuilder = PutObjectRequest.builder()
                .bucket(properties.getBucketName())
                .key(key)
                .contentType(format.contentType())
                .contentLength(contentLengthBytes);

        Map<String, String> requiredHeaders = new LinkedHashMap<>();
        requiredHeaders.put("Content-Type", format.contentType());

        if (properties.isEnforceSseAes256()) {
            putBuilder.serverSideEncryption(ServerSideEncryption.AES256);
            requiredHeaders.put("x-amz-server-side-encryption", "AES256");
        }

        Duration ttl = Duration.ofSeconds(properties.getPresignPutTtlSeconds());
        PresignedPutObjectRequest presigned = s3Presigner.presignPutObject(
                PutObjectPresignRequest.builder()
                        .signatureDuration(ttl)
                        .putObjectRequest(putBuilder.build())
                        .build());

        Instant expiresAt = clock.instant().plus(ttl);
        metricsService.recordCardPresigned("PUT", format);
        return new PresignedUrlResult(
                key,
                "PUT",
                presigned.url().toString(),
                expiresAt,
                Map.copyOf(requiredHeaders));
    }

    @Override
    public PresignedUrlResult createPresignedDownload(
            GitHubUsername username,
            String snapshotId,
            CardAssetFormat format) {
        String key = CardObjectKeyBuilder.buildCardKey(username, snapshotId, format);

        if (properties.isVerifyObjectExistsOnDownload()) {
            assertObjectExists(key);
        }

        Duration ttl = Duration.ofSeconds(properties.getPresignGetTtlSeconds());
        PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(
                GetObjectPresignRequest.builder()
                        .signatureDuration(ttl)
                        .getObjectRequest(GetObjectRequest.builder()
                                .bucket(properties.getBucketName())
                                .key(key)
                                .responseContentType(format.contentType())
                                .build())
                        .build());

        Instant expiresAt = clock.instant().plus(ttl);
        metricsService.recordCardPresigned("GET", format);
        return new PresignedUrlResult(
                key,
                "GET",
                presigned.url().toString(),
                expiresAt,
                Map.of());
    }

    @Override
    public String storeRenderedCard(
            GitHubUsername username,
            String snapshotId,
            CardAssetFormat format,
            byte[] content) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("Card asset payload must not be empty.");
        }
        validateSize(content.length);

        String validSnapshotId = CardObjectKeyBuilder.validateSnapshotId(snapshotId);
        String key = CardObjectKeyBuilder.buildCardKey(username, validSnapshotId, format);

        PutObjectRequest.Builder putBuilder = PutObjectRequest.builder()
                .bucket(properties.getBucketName())
                .key(key)
                .contentType(format.contentType())
                .contentLength((long) content.length);

        if (properties.isEnforceSseAes256()) {
            putBuilder.serverSideEncryption(ServerSideEncryption.AES256);
        }

        try {
            s3Client.putObject(putBuilder.build(), RequestBody.fromBytes(content));
        } catch (S3Exception ex) {
            throw new CardStorageException("Failed to upload rendered card asset to object storage.", ex);
        }

        eventPublisher.publishCardAssetReady(new CardAssetReadyEvent(
                UUID.randomUUID().toString(),
                "1.0",
                username.canonical(),
                validSnapshotId,
                key,
                format.contentType(),
                content.length,
                clock.instant()));

        metricsService.recordCardStored(format);
        return key;
    }

    private void assertObjectExists(String key) {
        try {
            s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(properties.getBucketName())
                    .key(key)
                    .build());
        } catch (NoSuchKeyException ex) {
            throw new CardAssetNotFoundException(key);
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                throw new CardAssetNotFoundException(key);
            }
            throw new CardStorageException("Failed to verify card asset in object storage.", ex);
        }
    }

    private void validateSize(long sizeBytes) {
        if (sizeBytes <= 0 || sizeBytes > properties.getMaxUploadBytes()) {
            throw new IllegalArgumentException(
                    "Card asset size must be between 1 byte and " + properties.getMaxUploadBytes() + " bytes.");
        }
    }
}
