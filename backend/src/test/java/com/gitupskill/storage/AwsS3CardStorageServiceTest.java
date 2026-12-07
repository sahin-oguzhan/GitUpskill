package com.gitupskill.storage;

import com.gitupskill.common.validation.GitHubUsername;
import com.gitupskill.events.ActivityFeedService;
import com.gitupskill.events.CardAssetReadyEvent;
import com.gitupskill.events.InMemoryDomainEventPublisher;
import com.gitupskill.observability.GitUpskillMetricsService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AwsS3CardStorageServiceTest {

    private S3Client s3Client;
    private S3Presigner presigner;
    private S3StorageProperties properties;
    private InMemoryDomainEventPublisher eventPublisher;
    private AwsS3CardStorageService storageService;
    private Instant fixedNow;

    @BeforeEach
    void setUp() {
        s3Client = mock(S3Client.class);
        properties = new S3StorageProperties();
        properties.setEndpoint("http://localhost:4566");
        properties.setRegion("eu-central-1");
        properties.setBucketName("gitupskill-assets");
        properties.setAccessKey("test");
        properties.setSecretKey("test");
        properties.setPathStyleAccess(true);
        properties.setEnforceSseAes256(true);
        properties.setPresignPutTtlSeconds(300);
        properties.setPresignGetTtlSeconds(3600);
        properties.setMaxUploadBytes(2_097_152);

        presigner = S3Presigner.builder()
                .region(Region.EU_CENTRAL_1)
                .endpointOverride(URI.create("http://localhost:4566"))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test")))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();

        eventPublisher = new InMemoryDomainEventPublisher(new ActivityFeedService());
        fixedNow = Instant.parse("2026-11-29T18:00:00Z");
        storageService = new AwsS3CardStorageService(
                s3Client, presigner, properties, eventPublisher,
                new GitUpskillMetricsService(new SimpleMeterRegistry()),
                Clock.fixed(fixedNow, ZoneOffset.UTC));
    }

    @AfterEach
    void tearDown() {
        presigner.close();
    }

    @Test
    void signsPutUrlWithSseAes256AndBoundedExpiry() {
        PresignedUrlResult result = storageService.createPresignedUpload(
                GitHubUsername.parse("OctoCat"),
                "snap-12345678",
                CardAssetFormat.PNG,
                128_000);

        assertThat(result.objectKey()).isEqualTo("cards/octocat/snap-12345678.png");
        assertThat(result.method()).isEqualTo("PUT");
        assertThat(result.expiresAt()).isEqualTo(fixedNow.plusSeconds(300));
        assertThat(result.requiredHeaders())
                .containsEntry("Content-Type", "image/png")
                .containsEntry("x-amz-server-side-encryption", "AES256");
        assertThat(result.url())
                .startsWith("http://localhost:4566/gitupskill-assets/cards/octocat/snap-12345678.png?")
                .contains("X-Amz-Algorithm=AWS4-HMAC-SHA256")
                .contains("X-Amz-Expires=300");
    }

    @Test
    void rejectsUnsupportedFormatOversizedUploadAndPathTraversalSnapshotId() {
        assertThatThrownBy(() -> CardAssetFormat.fromContentType("text/html"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CardObjectKeyBuilder.buildCardKey(
                GitHubUsername.parse("octocat"), "../etc/passwd", CardAssetFormat.PNG))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storageService.createPresignedUpload(
                GitHubUsername.parse("octocat"), "snap-12345678", CardAssetFormat.PNG, 3_000_000))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void verifiesExistenceBeforePresigningDownload() {
        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("missing").build());

        assertThatThrownBy(() -> storageService.createPresignedDownload(
                GitHubUsername.parse("octocat"), "snap-12345678", CardAssetFormat.PNG))
                .isInstanceOf(CardStorageService.CardAssetNotFoundException.class);

        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenReturn(HeadObjectResponse.builder().build());

        PresignedUrlResult download = storageService.createPresignedDownload(
                GitHubUsername.parse("octocat"), "snap-12345678", CardAssetFormat.SVG);

        assertThat(download.objectKey()).isEqualTo("cards/octocat/snap-12345678.svg");
        assertThat(download.method()).isEqualTo("GET");
        assertThat(download.expiresAt()).isEqualTo(fixedNow.plusSeconds(3600));
        assertThat(download.url())
                .contains("X-Amz-Algorithm=AWS4-HMAC-SHA256")
                .contains("X-Amz-Expires=3600");
    }

    @Test
    void storesRenderedCardWithEncryptionAndPublishesCardAssetReadyEvent() {
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().eTag("etag-1").build());

        byte[] pngPayload = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        String key = storageService.storeRenderedCard(
                GitHubUsername.parse("OctoCat"), "snap-98765432", CardAssetFormat.PNG, pngPayload);

        assertThat(key).isEqualTo("cards/octocat/snap-98765432.png");

        ArgumentCaptor<PutObjectRequest> putCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(putCaptor.capture(), any(RequestBody.class));
        assertThat(putCaptor.getValue().serverSideEncryption()).isEqualTo(ServerSideEncryption.AES256);
        assertThat(putCaptor.getValue().contentType()).isEqualTo("image/png");

        assertThat(eventPublisher.publishedEvents()).hasSize(1);
        assertThat(eventPublisher.publishedEvents().getFirst()).isInstanceOf(CardAssetReadyEvent.class);
    }
}
