package com.corepay.modules.report.application.service;
import com.corepay.modules.report.application.port.ReportSummaryPort;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class ReportService {
    private static final Logger log = LoggerFactory.getLogger(ReportService.class);
    private final ReportSummaryPort reportPort;
    
    public ReportService(ReportSummaryPort reportPort) {
        this.reportPort = reportPort;
    }
    
    public void processNewTransaction(BigDecimal amount) {
        log.info("[REPORT MODULE] Cập nhật báo cáo doanh thu với số tiền mới: {}", amount);
        reportPort.recordTransaction(amount);
    }
}