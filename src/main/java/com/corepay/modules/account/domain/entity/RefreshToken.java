package com.corepay.modules.account.domain.entity;

import java.time.Instant;

public class RefreshToken {
    private String token;
    private String userId;
    private Instant expiryDate;

    public RefreshToken(String token, String userId, Instant expiryDate) {
        this.token = token;
        this.userId = userId;
        this.expiryDate = expiryDate;
    }

    public static RefreshToken create(String token, String userId, Instant expiryDate) {
        return new RefreshToken(token, userId, expiryDate);
    }

    public String getToken() {
        return token;
    }

    public String getUserId() {
        return userId;
    }

    public Instant getExpiryDate() {
        return expiryDate;
    }
}
