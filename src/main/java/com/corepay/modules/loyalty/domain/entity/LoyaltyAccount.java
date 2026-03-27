package com.corepay.modules.loyalty.domain.entity;

import java.time.LocalDateTime;

public class LoyaltyAccount {
    private String id;
    private String userId;
    private int points;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public LoyaltyAccount(String id, String userId, int points) {
        this.id = id;
        this.userId = userId;
        this.points = points;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public static LoyaltyAccount create(String id, String userId) {
        return new LoyaltyAccount(id, userId, 0);
    }

    public void addPoints(int earnedPoints) {
        if (earnedPoints < 0) {
            throw new IllegalArgumentException("Earned points cannot be negative");
        }
        this.points += earnedPoints;
        this.updatedAt = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public int getPoints() { return points; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}