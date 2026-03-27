package com.corepay.modules.account.domain.entity;

import java.time.LocalDateTime;

public class User {
    private String id;
    private String username;
    private String passwordHash;
    private String pinHash;
    private String role;
    private UserStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public enum UserStatus {
        ACTIVE, LOCKED, BANNED
    }

    public User(String id, String username, String passwordHash, String pinHash, String role, UserStatus status) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.pinHash = pinHash;
        this.role = role;
        this.status = status;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public static User create(String id, String username, String passwordHash) {
        return new User(id, username, passwordHash, null, "ROLE_USER", UserStatus.ACTIVE);
    }

    public static User createAdmin(String id, String username, String passwordHash) {
        return new User(id, username, passwordHash, null, "ROLE_ADMIN", UserStatus.ACTIVE);
    }

    public void lock() {
        this.status = UserStatus.LOCKED;
        this.updatedAt = LocalDateTime.now();
    }

    public void updatePinHash(String pinHash) {
        this.pinHash = pinHash;
        this.updatedAt = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getPinHash() { return pinHash; }
    public String getRole() { return role; }
    public UserStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}