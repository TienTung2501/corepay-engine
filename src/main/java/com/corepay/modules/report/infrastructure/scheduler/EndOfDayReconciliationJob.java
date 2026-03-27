package com.corepay.modules.report.infrastructure.scheduler;

import com.corepay.modules.report.infrastructure.persistence.entity.DailySummaryJpaEntity;
import com.corepay.modules.report.infrastructure.persistence.repository.SpringDataDailySummaryRepo;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class EndOfDayReconciliationJob {

    private static final Logger log = LoggerFactory.getLogger(EndOfDayReconciliationJob.class);
    private final SpringDataDailySummaryRepo repo;

    public EndOfDayReconciliationJob(SpringDataDailySummaryRepo repo) {
        this.repo = repo;
    }

    // Runs at 23:59:59 every day
    @Scheduled(cron = "${app.report.end-of-day-cron:59 59 23 * * ?}", zone = "${app.timezone:Asia/Ho_Chi_Minh}")
    @SchedulerLock(name = "EndOfDayReconciliationJob", lockAtLeastFor = "1m", lockAtMostFor = "15m")
    public void executeEndOfDayReport() {
        LocalDate today = LocalDate.now();
        repo.findByReportDate(today).ifPresentOrElse(
            summary -> log.info("=== [DOI SOAT CUOI NGAY] Ngay {}: Tong GD = {}, Tong Tien = {} ===",
                    today, summary.getTotalTransactions(), summary.getTotalRevenue()),
            () -> log.info("=== [DOI SOAT CUOI NGAY] KHONG CO GIAO DICH NAO ===")
        );
    }
}