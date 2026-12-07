package com.gitupskill.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.kafka", name = {"enabled", "listener-enabled"}, havingValue = "true", matchIfMissing = true)
public class GitUpskillEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(GitUpskillEventConsumer.class);

    private final ActivityFeedService activityFeedService;

    public GitUpskillEventConsumer(ActivityFeedService activityFeedService) {
        this.activityFeedService = activityFeedService;
    }

    @KafkaListener(
            topics = "${app.kafka.scan-completed-topic:gitupskill.scan.completed}",
            groupId = "${spring.kafka.consumer.group-id:gitupskill-backend-group}")
    public void onScanCompleted(ScanCompletedEvent event) {
        boolean recorded = activityFeedService.recordScanCompleted(event);
        if (!recorded) {
            log.debug("Skipped duplicate ScanCompletedEvent eventId={}", event != null ? event.eventId() : "null");
        }
    }

    @KafkaListener(
            topics = "${app.kafka.level-up-topic:gitupskill.user.leveled-up}",
            groupId = "${spring.kafka.consumer.group-id:gitupskill-backend-group}")
    public void onUserLeveledUp(UserLeveledUpEvent event) {
        boolean recorded = activityFeedService.recordUserLeveledUp(event);
        if (!recorded) {
            log.debug("Skipped duplicate UserLeveledUpEvent eventId={}", event != null ? event.eventId() : "null");
        }
    }

    @KafkaListener(
            topics = "${app.kafka.card-asset-ready-topic:gitupskill.card.asset-ready}",
            groupId = "${spring.kafka.consumer.group-id:gitupskill-backend-group}")
    public void onCardAssetReady(CardAssetReadyEvent event) {
        boolean recorded = activityFeedService.recordCardAssetReady(event);
        if (!recorded) {
            log.debug("Skipped duplicate CardAssetReadyEvent eventId={}", event != null ? event.eventId() : "null");
        }
    }
}
