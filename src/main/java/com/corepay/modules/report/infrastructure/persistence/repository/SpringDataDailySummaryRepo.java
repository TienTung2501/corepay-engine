package com.corepay.modules.report.infrastructure.persistence.repository;
import com.corepay.modules.report.infrastructure.persistence.entity.DailySummaryJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;

public interface SpringDataDailySummaryRepo extends JpaRepository<DailySummaryJpaEntity, Long> {
    Optional<DailySummaryJpaEntity> findByReportDate(LocalDate date);
    boolean existsByReportDate(LocalDate date);
}