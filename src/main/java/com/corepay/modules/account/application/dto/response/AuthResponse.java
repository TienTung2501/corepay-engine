package com.corepay.modules.account.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AuthResponse {
    private String token;
    private String refreshToken;
    private String userId;
    
    public AuthResponse(String token, String userId) {
        this.token = token;
        this.userId = userId;
    }
}