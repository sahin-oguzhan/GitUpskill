package com.techtree.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.kafka", name = {"enabled", "listener-enabled"}, havingValue = "true", matchIfMissing = true)
public class TechTreeEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TechTreeEventConsumer.class);

    private final ActivityFeedService activityFeedService;

    public TechTreeEventConsumer(ActivityFeedService activityFeedService) {
        this.activityFeedService = activityFeedService;
    }

    @KafkaListener(
            topics = "${app.kafka.scan-completed-topic:techtree.scan.completed}",
            groupId = "${spring.kafka.consumer.group-id:techtree-backend-group}")
    public void onScanCompleted(ScanCompletedEvent event) {
        boolean recorded = activityFeedService.recordScanCompleted(event);
        if (!recorded) {
            log.debug("Skipped duplicate ScanCompletedEvent eventId={}", event != null ? event.eventId() : "null");
        }
    }

    @KafkaListener(
            topics = "${app.kafka.level-up-topic:techtree.user.leveled-up}",
            groupId = "${spring.kafka.consumer.group-id:techtree-backend-group}")
    public void onUserLeveledUp(UserLeveledUpEvent event) {
        boolean recorded = activityFeedService.recordUserLeveledUp(event);
        if (!recorded) {
            log.debug("Skipped duplicate UserLeveledUpEvent eventId={}", event != null ? event.eventId() : "null");
        }
    }

    @KafkaListener(
            topics = "${app.kafka.card-asset-ready-topic:techtree.card.asset-ready}",
            groupId = "${spring.kafka.consumer.group-id:techtree-backend-group}")
    public void onCardAssetReady(CardAssetReadyEvent event) {
        boolean recorded = activityFeedService.recordCardAssetReady(event);
        if (!recorded) {
            log.debug("Skipped duplicate CardAssetReadyEvent eventId={}", event != null ? event.eventId() : "null");
        }
    }
}
