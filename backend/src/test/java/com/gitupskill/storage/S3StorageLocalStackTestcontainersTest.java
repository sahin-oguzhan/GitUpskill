package com.gitupskill.storage;

import com.gitupskill.common.validation.GitHubUsername;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.testcontainers.containers.localstack.LocalStackContainer.Service.S3;

/**
 * Live LocalStack S3 integration test executing when Docker is available.
 */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration",
        "app.kafka.enabled=false",
        "app.kafka.listener-enabled=false",
        "app.security.jwt.secret=localstack-s3-test-signing-secret-with-at-least-32-bytes"
})
@Testcontainers(disabledWithoutDocker = true)
class S3StorageLocalStackTestcontainersTest {

    @Container
    static LocalStackContainer localstack = new LocalStackContainer(
            DockerImageName.parse("localstack/localstack:3"))
            .withServices(S3);

    @DynamicPropertySource
    static void configureS3(DynamicPropertyRegistry registry) {
        registry.add("app.aws.s3.endpoint", () -> localstack.getEndpointOverride(S3).toString());
        registry.add("app.aws.s3.region", localstack::getRegion);
        registry.add("app.aws.s3.access-key", localstack::getAccessKey);
        registry.add("app.aws.s3.secret-key", localstack::getSecretKey);
        registry.add("app.aws.s3.bucket-name", () -> "gitupskill-it-assets");
        registry.add("app.aws.s3.path-style-access", () -> "true");
    }

    @Autowired
    private S3Client s3Client;

    @Autowired
    private CardStorageService cardStorageService;

    @Test
    void uploadsAndPresignsCardAgainstLiveLocalStackS3() {
        s3Client.createBucket(CreateBucketRequest.builder().bucket("gitupskill-it-assets").build());

        byte[] payload = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47};
        String key = cardStorageService.storeRenderedCard(
                GitHubUsername.parse("octocat"), "snap-live-0001", CardAssetFormat.PNG, payload);

        assertThat(key).isEqualTo("cards/octocat/snap-live-0001.png");

        PresignedUrlResult download = cardStorageService.createPresignedDownload(
                GitHubUsername.parse("octocat"), "snap-live-0001", CardAssetFormat.PNG);

        assertThat(download.url()).contains("gitupskill-it-assets").contains("X-Amz-Signature");
    }
}
