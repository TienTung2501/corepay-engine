package com.corepay.modules.account.application.dto.response;

public class AdminUserResponse {
    private final String id;
    private final String username;
    private final String role;
    private final String status;

    public AdminUserResponse(String id, String username, String role, String status) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public String getStatus() {
        return status;
    }
}
