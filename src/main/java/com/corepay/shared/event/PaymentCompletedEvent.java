package com.corepay.shared.event;

public class PaymentCompletedEvent {
    private String paymentId;
    private String walletId;
    private String userId;
    private java.math.BigDecimal amount;

    public PaymentCompletedEvent() {}

    public PaymentCompletedEvent(String paymentId, String walletId, java.math.BigDecimal amount) {
        this(paymentId, walletId, null, amount);
    }

    public PaymentCompletedEvent(String paymentId, String walletId, String userId, java.math.BigDecimal amount) {
        this.paymentId = paymentId;
        this.walletId = walletId;
        this.userId = userId;
        this.amount = amount;
    }

    public String getPaymentId() { return paymentId; }
    public String getWalletId() { return walletId; }
    public String getUserId() { return userId; }
    public java.math.BigDecimal getAmount() { return amount; }
}