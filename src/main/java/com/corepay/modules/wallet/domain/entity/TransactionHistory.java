package com.corepay.modules.wallet.domain.entity;

import com.corepay.shared.util.TimeOrderedIdGenerator;

import java.math.BigDecimal;
import java.time.Instant;

public class TransactionHistory {
    private final String id;
    private final String sourceWalletId;
    private final String targetWalletId;
    private final BigDecimal amount;
    private final String transactionType;
    private final String status;
    private final String referenceKey;
    private final Instant createdAt;

    private TransactionHistory(String id,
                               String sourceWalletId,
                               String targetWalletId,
                               BigDecimal amount,
                               String transactionType,
                               String status,
                               String referenceKey,
                               Instant createdAt) {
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
                TimeOrderedIdGenerator.nextId(),
                null,
                walletId,
                amount,
                "DEPOSIT",
                "SUCCESS",
                "DEPOSIT-" + TimeOrderedIdGenerator.nextId(),
                Instant.now()
        );
    }

    public static TransactionHistory transfer(String sourceWalletId, String targetWalletId, BigDecimal amount, String referencePrefix) {
        return new TransactionHistory(
                TimeOrderedIdGenerator.nextId(),
                sourceWalletId,
                targetWalletId,
                amount,
                "TRANSFER",
                "SUCCESS",
                referencePrefix + "-" + TimeOrderedIdGenerator.nextId(),
                Instant.now()
        );
    }

    public static TransactionHistory transferWithReference(String sourceWalletId,
                                                           String targetWalletId,
                                                           BigDecimal amount,
                                                           String referenceKey) {
        return new TransactionHistory(
                TimeOrderedIdGenerator.nextId(),
                sourceWalletId,
                targetWalletId,
                amount,
                "TRANSFER",
                "SUCCESS",
                referenceKey,
                Instant.now()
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

    public Instant getCreatedAt() {
        return createdAt;
    }
}
