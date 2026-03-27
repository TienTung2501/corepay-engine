package com.corepay.modules.payment.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentOrder {
    private String id;
    private String walletId;
    private String provider;
    private String billCode;
    private BigDecimal amount;
    private PaymentStatus status;
    private LocalDateTime createdAt;

    public enum PaymentStatus {
        INIT, PROCESSING, SUCCESS, FAILED
    }

    public PaymentOrder(String id, String walletId, String provider, String billCode, BigDecimal amount, PaymentStatus status) {
        this.id = id;
        this.walletId = walletId;
        this.provider = provider;
        this.billCode = billCode;
        this.amount = amount;
        this.status = status;
        this.createdAt = LocalDateTime.now();
    }

    public static PaymentOrder create(String id, String walletId, String provider, String billCode, BigDecimal amount) {
        return new PaymentOrder(id, walletId, provider, billCode, amount, PaymentStatus.INIT);
    }

    public void markAsProcessing() {
        this.status = PaymentStatus.PROCESSING;
    }

    public void markAsSuccess() {
        this.status = PaymentStatus.SUCCESS;
    }

    public void markAsFailed() {
        this.status = PaymentStatus.FAILED;
    }

    public String getId() { return id; }
    public String getWalletId() { return walletId; }
    public String getProvider() { return provider; }
    public String getBillCode() { return billCode; }
    public BigDecimal getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}