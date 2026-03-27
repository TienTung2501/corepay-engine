package com.corepay.modules.payment.infrastructure.persistence.repository;

import com.corepay.modules.payment.infrastructure.persistence.entity.OutboxJpaEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataOutboxRepository extends JpaRepository<OutboxJpaEntity, String> {
    List<OutboxJpaEntity> findByStatus(String status);
    List<OutboxJpaEntity> findByStatusOrderByCreatedAtAsc(String status, Pageable pageable);
}