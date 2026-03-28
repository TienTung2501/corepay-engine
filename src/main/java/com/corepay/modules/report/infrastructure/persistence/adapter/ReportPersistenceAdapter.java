package com.corepay.modules.report.infrastructure.persistence.adapter;

import com.corepay.modules.report.application.port.ReportSummaryPort;
import com.corepay.modules.report.infrastructure.persistence.repository.SpringDataDailySummaryRepo;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
public class ReportPersistenceAdapter implements ReportSummaryPort {

    private final SpringDataDailySummaryRepo repo;

    public ReportPersistenceAdapter(SpringDataDailySummaryRepo repo) {
        this.repo = repo;
    }

    @Override
    @Transactional
    public void recordTransaction(BigDecimal amount) {
        repo.upsertSummary(LocalDate.now(), amount);
    }
}