package com.gitupskill.events;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory domain event publisher active in lightweight unit/MockMvc profiles
 * when Kafka auto-configuration is excluded.
 */
public class InMemoryDomainEventPublisher implements DomainEventPublisher {

    private final ActivityFeedService activityFeedService;
    private final CopyOnWriteArrayList<Object> publishedEvents = new CopyOnWriteArrayList<>();

    public InMemoryDomainEventPublisher(ActivityFeedService activityFeedService) {
        this.activityFeedService = activityFeedService;
    }

    @Override
    public void publishScanCompleted(ScanCompletedEvent event) {
        publishedEvents.add(event);
        activityFeedService.recordScanCompleted(event);
    }

    @Override
    public void publishUserLeveledUp(UserLeveledUpEvent event) {
        publishedEvents.add(event);
        activityFeedService.recordUserLeveledUp(event);
    }

    @Override
    public void publishCardAssetReady(CardAssetReadyEvent event) {
        publishedEvents.add(event);
        activityFeedService.recordCardAssetReady(event);
    }

    public List<Object> publishedEvents() {
        return List.copyOf(publishedEvents);
    }

    public void clear() {
        publishedEvents.clear();
    }
}
