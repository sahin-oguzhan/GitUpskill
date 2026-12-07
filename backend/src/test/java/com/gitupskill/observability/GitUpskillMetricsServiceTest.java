package com.gitupskill.observability;

import com.gitupskill.domain.CharacterRank;
import com.gitupskill.storage.CardAssetFormat;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class GitUpskillMetricsServiceTest {

    @Test
    void recordsBoundedDomainCountersAndTimers() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        GitUpskillMetricsService metrics = new GitUpskillMetricsService(registry);

        metrics.recordScanCompleted(CharacterRank.DIAMOND, Duration.ofMillis(240));
        metrics.recordLevelUp(CharacterRank.GRAND_ARCHITECT);
        metrics.recordCardPresigned("PUT", CardAssetFormat.PNG);
        metrics.recordCardStored(CardAssetFormat.SVG);

        assertThat(registry.get("gitupskill.scans.completed").tag("rank", "DIAMOND").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.get("gitupskill.scans.duration").tag("rank", "DIAMOND").timer().count())
                .isEqualTo(1L);
        assertThat(registry.get("gitupskill.levelups.total").tag("new_rank", "GRAND_ARCHITECT").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.get("gitupskill.cards.presigned").tag("method", "PUT").tag("format", "png").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.get("gitupskill.cards.stored").tag("format", "svg").counter().count())
                .isEqualTo(1.0);
    }
}
