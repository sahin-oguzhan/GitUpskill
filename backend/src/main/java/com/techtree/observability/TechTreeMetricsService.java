package com.techtree.observability;

import com.techtree.domain.CharacterRank;
import com.techtree.storage.CardAssetFormat;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Low-cardinality Micrometer telemetry for TechTree domain operations.
 * Never records PII, GitHub usernames, raw tokens, or presigned URLs as metric tags.
 */
@Service
public class TechTreeMetricsService {

    private final MeterRegistry meterRegistry;

    public TechTreeMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordScanCompleted(CharacterRank rank, Duration duration) {
        meterRegistry.counter("techtree.scans.completed", "rank", rank.name()).increment();
        Timer.builder("techtree.scans.duration")
                .tag("rank", rank.name())
                .register(meterRegistry)
                .record(duration);
    }

    public void recordLevelUp(CharacterRank newRank) {
        meterRegistry.counter("techtree.levelups.total", "new_rank", newRank.name()).increment();
    }

    public void recordCardPresigned(String method, CardAssetFormat format) {
        meterRegistry.counter(
                "techtree.cards.presigned",
                "method", method,
                "format", format.extension()
        ).increment();
    }

    public void recordCardStored(CardAssetFormat format) {
        meterRegistry.counter(
                "techtree.cards.stored",
                "format", format.extension()
        ).increment();
    }
}
