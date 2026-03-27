package com.corepay.modules.report.application.port;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface ReportSummaryPort {
    void recordTransaction(BigDecimal amount);
    void ensureSummaryExists(LocalDate reportDate);
}