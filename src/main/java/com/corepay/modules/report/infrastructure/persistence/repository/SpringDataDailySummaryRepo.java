package com.corepay.modules.report.infrastructure.persistence.repository;

import com.corepay.modules.report.infrastructure.persistence.entity.DailySummaryJpaEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public interface SpringDataDailySummaryRepo extends JpaRepository<DailySummaryJpaEntity, Long> {
    Optional<DailySummaryJpaEntity> findByReportDate(LocalDate date);
    boolean existsByReportDate(LocalDate date);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query(value = """
                        INSERT INTO daily_summaries (report_date, total_transactions, total_revenue, version)
                        VALUES (:reportDate, 1, :amount, 0)
                        ON CONFLICT (report_date)
                        DO UPDATE SET
                            total_transactions = daily_summaries.total_transactions + 1,
                            total_revenue = daily_summaries.total_revenue + EXCLUDED.total_revenue,
                            version = daily_summaries.version + 1
                        """, nativeQuery = true)
        int upsertSummary(@Param("reportDate") LocalDate reportDate,
                                            @Param("amount") BigDecimal amount);
}