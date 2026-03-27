package com.corepay.modules.loyalty.infrastructure.persistence.repository;

import com.corepay.modules.loyalty.infrastructure.persistence.entity.LoyaltyAccountJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SpringDataLoyaltyRepository extends JpaRepository<LoyaltyAccountJpaEntity, String> {
    Optional<LoyaltyAccountJpaEntity> findByUserId(String userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM LoyaltyAccountJpaEntity l WHERE l.userId = :userId")
    Optional<LoyaltyAccountJpaEntity> findByUserIdForUpdate(@Param("userId") String userId);
}