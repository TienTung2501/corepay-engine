package com.corepay.modules.wallet.domain.entity;

import com.corepay.modules.wallet.domain.exception.InsufficientBalanceException;
import java.math.BigDecimal;

public class Wallet {
    private String id;
    private String userId;
    private BigDecimal balance;
    private String currency;
    private Long version;

    public Wallet(String id, String userId, BigDecimal balance, String currency, Long version) {
        this.id = id;
        this.userId = userId;
        this.balance = balance;
        this.currency = currency;
        this.version = version;
    }

    public static Wallet create(String id, String userId, String currency) {
        return new Wallet(id, userId, BigDecimal.ZERO, currency, 0L);
    }

    public void deposit(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Deposit amount must be greater than 0");
        }
        this.balance = this.balance.add(amount);
    }

    public void withdraw(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be greater than 0");
        }
        if (this.balance.compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }
        this.balance = this.balance.subtract(amount);
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public BigDecimal getBalance() { return balance; }
    public String getCurrency() { return currency; }
    public Long getVersion() { return version; }
}