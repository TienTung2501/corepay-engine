package com.corepay.modules.report.infrastructure.scheduler;

import com.corepay.modules.report.application.port.ReportSummaryPort;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DailySummaryPrewarmJob {

    private static final Logger log = LoggerFactory.getLogger(DailySummaryPrewarmJob.class);

    private final ReportSummaryPort reportSummaryPort;

    public DailySummaryPrewarmJob(ReportSummaryPort reportSummaryPort) {
        this.reportSummaryPort = reportSummaryPort;
    }

    @Scheduled(cron = "${app.report.prewarm-next-day-cron:0 55 23 * * ?}", zone = "${app.timezone:Asia/Ho_Chi_Minh}")
    @SchedulerLock(name = "DailySummaryPrewarmJob", lockAtLeastFor = "30s", lockAtMostFor = "5m")
    public void prewarmTomorrowSummary() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        reportSummaryPort.ensureSummaryExists(tomorrow);
        log.info("Prewarmed daily summary row for {}", tomorrow);
    }
}
