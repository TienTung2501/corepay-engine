package com.corepay.modules.wallet.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class TransactionHistory {
    private final String id;
    private final String sourceWalletId;
    private final String targetWalletId;
    private final BigDecimal amount;
    private final String transactionType;
    private final String status;
    private final String referenceKey;
    private final LocalDateTime createdAt;

    private TransactionHistory(String id,
                               String sourceWalletId,
                               String targetWalletId,
                               BigDecimal amount,
                               String transactionType,
                               String status,
                               String referenceKey,
                               LocalDateTime createdAt) {
        this.id = id;
        this.sourceWalletId = sourceWalletId;
        this.targetWalletId = targetWalletId;
        this.amount = amount;
        this.transactionType = transactionType;
        this.status = status;
        this.referenceKey = referenceKey;
        this.createdAt = createdAt;
    }

    public static TransactionHistory deposit(String walletId, BigDecimal amount) {
        return new TransactionHistory(
                UUID.randomUUID().toString(),
                null,
                walletId,
                amount,
                "DEPOSIT",
                "SUCCESS",
                "DEPOSIT-" + UUID.randomUUID(),
                LocalDateTime.now()
        );
    }

    public static TransactionHistory transfer(String sourceWalletId, String targetWalletId, BigDecimal amount, String referencePrefix) {
        return new TransactionHistory(
                UUID.randomUUID().toString(),
                sourceWalletId,
                targetWalletId,
                amount,
                "TRANSFER",
                "SUCCESS",
                referencePrefix + "-" + UUID.randomUUID(),
                LocalDateTime.now()
        );
    }

    public String getId() {
        return id;
    }

    public String getSourceWalletId() {
        return sourceWalletId;
    }

    public String getTargetWalletId() {
        return targetWalletId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public String getStatus() {
        return status;
    }

    public String getReferenceKey() {
        return referenceKey;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
