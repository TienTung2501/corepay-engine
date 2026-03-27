package com.corepay.modules.account.infrastructure.persistence.repository;

import com.corepay.modules.account.infrastructure.persistence.entity.RefreshTokenJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface SpringDataRefreshTokenRepository extends JpaRepository<RefreshTokenJpaEntity, String> {
    Optional<RefreshTokenJpaEntity> findByToken(String token);
    void deleteByToken(String token);
    void deleteByUserId(String userId);
    long deleteByExpiryDateBefore(Instant expiryDate);
}