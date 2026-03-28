package com.corepay.modules.report.application.port;

import java.math.BigDecimal;

public interface ReportSummaryPort {
    void recordTransaction(BigDecimal amount);
}