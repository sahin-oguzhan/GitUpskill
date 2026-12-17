package com.gitupskill.scan;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Schedules weekly Monday 00:00 (Europe/Istanbul) profile refreshes and periodic
 * engine-version upgrade sweeps when {@code app.scanner.rescan-enabled=true}.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.scanner.rescan-enabled", havingValue = "true", matchIfMissing = true)
public class ProfileRescanScheduler {

    private final ProfileRescanService rescanService;

    public ProfileRescanScheduler(ProfileRescanService rescanService) {
        this.rescanService = rescanService;
    }

    @Scheduled(
            cron = "${app.scanner.rescan-weekly-cron:0 0 0 * * MON}",
            zone = "${app.scanner.rescan-zone:Europe/Istanbul}")
    public void runWeeklyRescan() {
        rescanService.runRescanBatch(true);
    }

    @Scheduled(
            fixedDelayString = "${app.scanner.rescan-version-sweep-delay-ms:1800000}",
            initialDelayString = "${app.scanner.rescan-initial-delay-ms:30000}")
    public void runVersionUpgradeSweep() {
        rescanService.runRescanBatch(false);
    }
}
