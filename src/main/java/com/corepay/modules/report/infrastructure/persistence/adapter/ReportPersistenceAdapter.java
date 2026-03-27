package com.corepay.modules.report.infrastructure.persistence.adapter;

import com.corepay.modules.report.application.port.ReportSummaryPort;
import com.corepay.modules.report.infrastructure.persistence.entity.DailySummaryJpaEntity;
import com.corepay.modules.report.infrastructure.persistence.repository.SpringDataDailySummaryRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
public class ReportPersistenceAdapter implements ReportSummaryPort {

    private static final Logger log = LoggerFactory.getLogger(ReportPersistenceAdapter.class);

    private final SpringDataDailySummaryRepo repo;

    public ReportPersistenceAdapter(SpringDataDailySummaryRepo repo) {
        this.repo = repo;
    }

    @Override
    @Transactional
    @Retryable(
        retryFor = {
            org.springframework.orm.ObjectOptimisticLockingFailureException.class,
            DataIntegrityViolationException.class
        },
        maxAttempts = 5,
        backoff = @Backoff(delay = 100, multiplier = 2)
    )
    public void recordTransaction(BigDecimal amount) {
        LocalDate today = LocalDate.now();
        DailySummaryJpaEntity summary = repo.findByReportDate(today)
                .orElseGet(() -> {
                    DailySummaryJpaEntity entity = new DailySummaryJpaEntity();
                    entity.setReportDate(today);
                    return entity;
                });
        
        summary.setTotalTransactions(summary.getTotalTransactions() + 1);
        summary.setTotalRevenue(summary.getTotalRevenue().add(amount));
        repo.save(summary);
    }

    @Override
    @Transactional
    public void ensureSummaryExists(LocalDate reportDate) {
        if (repo.existsByReportDate(reportDate)) {
            return;
        }

        DailySummaryJpaEntity entity = new DailySummaryJpaEntity();
        entity.setReportDate(reportDate);
        try {
            repo.save(entity);
        } catch (DataIntegrityViolationException duplicateCreate) {
            // Another node/thread inserted the same date first. This is safe to ignore.
            log.debug("Daily summary for {} already exists", reportDate);
        }
    }
}