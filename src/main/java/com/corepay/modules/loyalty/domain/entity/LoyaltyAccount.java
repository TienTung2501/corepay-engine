package com.corepay.modules.loyalty.domain.entity;

import java.time.Instant;

public class LoyaltyAccount {
    private String id;
    private String userId;
    private int points;
    private Instant createdAt;
    private Instant updatedAt;

    public LoyaltyAccount(String id, String userId, int points) {
        this.id = id;
        this.userId = userId;
        this.points = points;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public static LoyaltyAccount create(String id, String userId) {
        return new LoyaltyAccount(id, userId, 0);
    }

    public void addPoints(int earnedPoints) {
        if (earnedPoints < 0) {
            throw new IllegalArgumentException("Earned points cannot be negative");
        }
        this.points += earnedPoints;
        this.updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public int getPoints() { return points; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}