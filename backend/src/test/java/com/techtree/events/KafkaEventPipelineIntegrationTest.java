package com.techtree.events;

import com.techtree.domain.CharacterRank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Live Apache Kafka integration test using @EmbeddedKafka verifying topic publishing,
 * JSON serialization/deserialization, @KafkaListener consumption, and duplicate eventId idempotency.
 */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.kafka.consumer.group-id=techtree-embedded-kafka-test",
        "spring.kafka.consumer.auto-offset-reset=earliest",
        "app.kafka.enabled=true",
        "app.kafka.listener-enabled=true",
        "app.security.jwt.secret=embedded-kafka-test-signing-secret-with-at-least-32-bytes"
})
@EmbeddedKafka(
        partitions = 1,
        topics = {
                "techtree.scan.completed",
                "techtree.user.leveled-up",
                "techtree.card.asset-ready"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class KafkaEventPipelineIntegrationTest {

    @Autowired
    private DomainEventPublisher eventPublisher;

    @Autowired
    private ActivityFeedService activityFeedService;

    @BeforeEach
    void resetFeed() {
        activityFeedService.clear();
    }

    @Test
    void publishesAndConsumesAllThreeDomainEventsIdempotentlyThroughKafka() throws Exception {
        assertThat(eventPublisher).isInstanceOf(KafkaDomainEventPublisher.class);

        Instant now = Instant.parse("2026-11-29T19:00:00Z");
        ScanCompletedEvent scanEvent = new ScanCompletedEvent(
                "evt-scan-001", "1.0", "snap-00000001", "octocat", "OctoCat",
                1500, 4, 2, CharacterRank.BATTLEMAGE, CharacterRank.APPRENTICE, 6, 3, now);
        UserLeveledUpEvent levelUpEvent = new UserLeveledUpEvent(
                "evt-lvl-001", "1.0", "octocat", "OctoCat",
                2, 4, CharacterRank.APPRENTICE, CharacterRank.BATTLEMAGE, 1500, now.plusSeconds(1));
        CardAssetReadyEvent cardEvent = new CardAssetReadyEvent(
                "evt-card-001", "1.0", "octocat", "snap-00000001",
                "cards/octocat/snap-00000001.png", "image/png", 42_000, now.plusSeconds(2));

        eventPublisher.publishScanCompleted(scanEvent);
        // Send duplicate eventId immediately to test at-least-once idempotency
        eventPublisher.publishScanCompleted(scanEvent);
        eventPublisher.publishUserLeveledUp(levelUpEvent);
        eventPublisher.publishCardAssetReady(cardEvent);

        // Wait up to 10s for asynchronous EmbeddedKafka consumer delivery
        long deadline = System.currentTimeMillis() + 10_000;
        List<ActivityEntry> entries = List.of();
        while (System.currentTimeMillis() < deadline) {
            entries = activityFeedService.getRecentActivity("octocat");
            if (entries.size() >= 3) {
                break;
            }
            Thread.sleep(100);
        }

        // Wait briefly to confirm duplicate scan event was NOT appended a second time
        Thread.sleep(300);
        entries = activityFeedService.getRecentActivity("octocat");

        assertThat(entries).hasSize(3);
        assertThat(entries).extracting(ActivityEntry::eventType)
                .containsExactlyInAnyOrder("SCAN_COMPLETED", "USER_LEVELED_UP", "CARD_ASSET_READY");
    }
}
