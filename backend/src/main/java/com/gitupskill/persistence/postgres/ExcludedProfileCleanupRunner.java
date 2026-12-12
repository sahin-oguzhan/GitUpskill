package com.gitupskill.persistence.postgres;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Idempotently removes excluded/test accounts from leaderboard and snapshot tables on startup.
 */
@Component
@ConditionalOnBean({ScanProfileJpaRepository.class, ScanSnapshotJpaRepository.class})
public class ExcludedProfileCleanupRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ExcludedProfileCleanupRunner.class);
    private static final List<String> CLEANUP_USERNAMES = List.of("github", "sindresorhus");

    private final ScanProfileJpaRepository profileRepository;
    private final ScanSnapshotJpaRepository snapshotRepository;

    public ExcludedProfileCleanupRunner(
            ScanProfileJpaRepository profileRepository,
            ScanSnapshotJpaRepository snapshotRepository) {
        this.profileRepository = profileRepository;
        this.snapshotRepository = snapshotRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (String canonical : CLEANUP_USERNAMES) {
            try {
                long deletedProfiles = profileRepository.deleteByCanonicalUsername(canonical);
                boolean hadSnapshot = snapshotRepository.existsById(canonical);
                if (hadSnapshot) {
                    snapshotRepository.deleteById(canonical);
                }
                if (deletedProfiles > 0 || hadSnapshot) {
                    log.info("Removed excluded profile username={} deletedProfiles={} deletedSnapshot={}",
                            canonical, deletedProfiles, hadSnapshot);
                }
            } catch (Exception ex) {
                log.warn("Failed excluded profile cleanup username={} errorClass={}",
                        canonical, ex.getClass().getSimpleName());
            }
        }
    }
}
