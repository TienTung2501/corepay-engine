package com.corepay.modules.loyalty.infrastructure.persistence.repository;

import com.corepay.modules.loyalty.infrastructure.persistence.entity.LoyaltyProcessedEventJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataLoyaltyProcessedEventRepository extends JpaRepository<LoyaltyProcessedEventJpaEntity, String> {
}
