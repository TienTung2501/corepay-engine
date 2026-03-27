package com.corepay.modules.wallet.infrastructure.persistence.repository;

import com.corepay.modules.wallet.infrastructure.persistence.entity.TransactionHistoryJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataTransactionHistoryRepository extends JpaRepository<TransactionHistoryJpaEntity, String> {
}
