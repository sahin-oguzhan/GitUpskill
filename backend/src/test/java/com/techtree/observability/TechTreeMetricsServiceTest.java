package com.techtree.observability;

import com.techtree.domain.CharacterRank;
import com.techtree.storage.CardAssetFormat;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class TechTreeMetricsServiceTest {

    @Test
    void recordsBoundedDomainCountersAndTimers() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        TechTreeMetricsService metrics = new TechTreeMetricsService(registry);

        metrics.recordScanCompleted(CharacterRank.BATTLEMAGE, Duration.ofMillis(240));
        metrics.recordLevelUp(CharacterRank.GRAND_ARCHITECT);
        metrics.recordCardPresigned("PUT", CardAssetFormat.PNG);
        metrics.recordCardStored(CardAssetFormat.SVG);

        assertThat(registry.get("techtree.scans.completed").tag("rank", "BATTLEMAGE").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.get("techtree.scans.duration").tag("rank", "BATTLEMAGE").timer().count())
                .isEqualTo(1L);
        assertThat(registry.get("techtree.levelups.total").tag("new_rank", "GRAND_ARCHITECT").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.get("techtree.cards.presigned").tag("method", "PUT").tag("format", "png").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.get("techtree.cards.stored").tag("format", "svg").counter().count())
                .isEqualTo(1.0);
    }
}
