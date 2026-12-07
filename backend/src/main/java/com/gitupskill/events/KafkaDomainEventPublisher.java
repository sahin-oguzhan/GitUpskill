package com.gitupskill.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;

/**
 * Publishes domain events to Apache Kafka keyed by canonicalUsername so per-user
 * events remain strictly ordered within a single partition.
 */
public class KafkaDomainEventPublisher implements DomainEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaDomainEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final KafkaEventProperties properties;

    public KafkaDomainEventPublisher(
            KafkaTemplate<String, Object> kafkaTemplate,
            KafkaEventProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Override
    public void publishScanCompleted(ScanCompletedEvent event) {
        sendSafely(properties.getScanCompletedTopic(), event.canonicalUsername(), event, "ScanCompletedEvent");
    }

    @Override
    public void publishUserLeveledUp(UserLeveledUpEvent event) {
        sendSafely(properties.getLevelUpTopic(), event.canonicalUsername(), event, "UserLeveledUpEvent");
    }

    @Override
    public void publishCardAssetReady(CardAssetReadyEvent event) {
        sendSafely(properties.getCardAssetReadyTopic(), event.canonicalUsername(), event, "CardAssetReadyEvent");
    }

    private void sendSafely(String topic, String key, Object payload, String eventType) {
        try {
            kafkaTemplate.send(topic, key, payload).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.warn("Kafka async publish failed eventType={} topic={} errorClass={}",
                            eventType, topic, ex.getClass().getSimpleName());
                }
            });
        } catch (RuntimeException ex) {
            log.warn("Kafka publish failed eventType={} topic={} errorClass={}",
                    eventType, topic, ex.getClass().getSimpleName());
        }
    }
}
