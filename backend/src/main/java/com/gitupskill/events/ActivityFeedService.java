package com.gitupskill.events;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Idempotent activity feed backed by a bounded Caffeine eventId deduplication cache
 * to safely absorb at-least-once Kafka redeliveries.
 */
@Service
public class ActivityFeedService {

    private static final int MAX_ENTRIES_PER_USER = 25;

    private final Cache<String, Boolean> processedEventIds = Caffeine.newBuilder()
            .maximumSize(50_000)
            .expireAfterWrite(Duration.ofHours(24))
            .build();

    private final Cache<String, Deque<ActivityEntry>> userActivities = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterAccess(Duration.ofHours(6))
            .build();

    public boolean recordScanCompleted(ScanCompletedEvent event) {
        if (event == null || !claimEventId(event.eventId())) {
            return false;
        }
        String summary = String.format(
                "Scanned %d repositories: %d XP (Level %d — %s, %d skills unlocked)",
                event.scannedReposCount(),
                event.totalXp(),
                event.level(),
                event.characterRank().displayTitleTr(),
                event.unlockedNodesCount());
        append(event.canonicalUsername(), new ActivityEntry(
                event.eventId(), "SCAN_COMPLETED", event.canonicalUsername(), summary, event.occurredAt()));
        return true;
    }

    public boolean recordUserLeveledUp(UserLeveledUpEvent event) {
        if (event == null || !claimEventId(event.eventId())) {
            return false;
        }
        String summary = event.previousRank() != event.newRank()
                ? String.format("Evolved from %s to %s (Level %d -> %d, %d XP)",
                        event.previousRank().displayTitleTr(),
                        event.newRank().displayTitleTr(),
                        event.previousLevel(),
                        event.newLevel(),
                        event.totalXp())
                : String.format("Leveled up from Level %d to Level %d (%s, %d XP)",
                        event.previousLevel(),
                        event.newLevel(),
                        event.newRank().displayTitleTr(),
                        event.totalXp());
        append(event.canonicalUsername(), new ActivityEntry(
                event.eventId(), "USER_LEVELED_UP", event.canonicalUsername(), summary, event.occurredAt()));
        return true;
    }

    public boolean recordCardAssetReady(CardAssetReadyEvent event) {
        if (event == null || !claimEventId(event.eventId())) {
            return false;
        }
        String summary = String.format(
                "Holographic card asset stored (%s, %d bytes)",
                event.contentType(), event.sizeBytes());
        append(event.canonicalUsername(), new ActivityEntry(
                event.eventId(), "CARD_ASSET_READY", event.canonicalUsername(), summary, event.occurredAt()));
        return true;
    }

    public List<ActivityEntry> getRecentActivity(String canonicalUsername) {
        if (canonicalUsername == null || canonicalUsername.isBlank()) {
            return List.of();
        }
        Deque<ActivityEntry> deque = userActivities.getIfPresent(canonicalUsername);
        if (deque == null) {
            return List.of();
        }
        synchronized (deque) {
            return List.copyOf(deque);
        }
    }

    public void clear() {
        processedEventIds.invalidateAll();
        userActivities.invalidateAll();
    }

    private boolean claimEventId(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            return false;
        }
        return processedEventIds.asMap().putIfAbsent(eventId, Boolean.TRUE) == null;
    }

    private void append(String canonicalUsername, ActivityEntry entry) {
        Deque<ActivityEntry> deque = userActivities.get(canonicalUsername, k -> new ArrayDeque<>());
        synchronized (deque) {
            deque.addFirst(entry);
            while (deque.size() > MAX_ENTRIES_PER_USER) {
                deque.removeLast();
            }
        }
    }
}
