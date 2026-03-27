package com.corepay.modules.account.infrastructure.scheduler;

import com.corepay.modules.account.domain.port.RefreshTokenRepository;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class RefreshTokenCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenCleanupJob.class);
    private final RefreshTokenRepository refreshTokenRepository;

    public RefreshTokenCleanupJob(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Scheduled(cron = "${app.auth.refresh-token-cleanup-cron:0 0 3 * * ?}", zone = "${app.timezone:Asia/Ho_Chi_Minh}")
    @SchedulerLock(name = "RefreshTokenCleanupJob_cleanupExpiredRefreshTokens", lockAtLeastFor = "30s", lockAtMostFor = "5m")
    @Transactional
    public void cleanupExpiredRefreshTokens() {
        long deleted = refreshTokenRepository.deleteByExpiryDateBefore(Instant.now());
        if (deleted > 0) {
            log.info("Da don dep {} refresh token het han", deleted);
        }
    }
}
