package com.corepay.modules.wallet.infrastructure.persistence.repository;

import com.corepay.modules.wallet.infrastructure.persistence.entity.WalletJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface SpringDataWalletRepository extends JpaRepository<WalletJpaEntity, String> {
    Optional<WalletJpaEntity> findByUserId(String userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM WalletJpaEntity w WHERE w.id = :id")
    Optional<WalletJpaEntity> findByIdForUpdate(@Param("id") String id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE WalletJpaEntity w SET w.balance = w.balance - :amount " +
            "WHERE w.id = :walletId AND w.balance >= :amount")
    int debitIfSufficient(@Param("walletId") String walletId,
                          @Param("amount") BigDecimal amount);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE WalletJpaEntity w SET w.balance = w.balance + :amount WHERE w.id = :walletId")
    int credit(@Param("walletId") String walletId,
               @Param("amount") BigDecimal amount);
}