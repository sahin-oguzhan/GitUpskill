package com.gitupskill.events;

public interface DomainEventPublisher {

    void publishScanCompleted(ScanCompletedEvent event);

    void publishUserLeveledUp(UserLeveledUpEvent event);

    void publishCardAssetReady(CardAssetReadyEvent event);
}
