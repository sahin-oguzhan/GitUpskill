package com.gitupskill.observability;

import com.gitupskill.domain.CharacterRank;
import com.gitupskill.storage.CardAssetFormat;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Low-cardinality Micrometer telemetry for GitUpskill domain operations.
 * Never records PII, GitHub usernames, raw tokens, or presigned URLs as metric tags.
 */
@Service
public class GitUpskillMetricsService {

    private final MeterRegistry meterRegistry;

    public GitUpskillMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordScanCompleted(CharacterRank rank, Duration duration) {
        meterRegistry.counter("gitupskill.scans.completed", "rank", rank.name()).increment();
        Timer.builder("gitupskill.scans.duration")
                .tag("rank", rank.name())
                .register(meterRegistry)
                .record(duration);
    }

    public void recordLevelUp(CharacterRank newRank) {
        meterRegistry.counter("gitupskill.levelups.total", "new_rank", newRank.name()).increment();
    }

    public void recordCardPresigned(String method, CardAssetFormat format) {
        meterRegistry.counter(
                "gitupskill.cards.presigned",
                "method", method,
                "format", format.extension()
        ).increment();
    }

    public void recordCardStored(CardAssetFormat format) {
        meterRegistry.counter(
                "gitupskill.cards.stored",
                "format", format.extension()
        ).increment();
    }
}
