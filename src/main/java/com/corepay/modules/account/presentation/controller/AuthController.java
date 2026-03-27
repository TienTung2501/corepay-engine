package com.corepay.modules.account.presentation.controller;

import com.corepay.modules.account.application.dto.request.LoginRequest;
import com.corepay.modules.account.application.dto.request.LogoutRequest;
import com.corepay.modules.account.application.dto.request.RegisterRequest;
import com.corepay.modules.account.application.dto.request.RefreshTokenRequest;
import com.corepay.modules.account.application.dto.request.ChangePinRequest;
import com.corepay.modules.account.application.dto.request.SetupPinRequest;
import com.corepay.modules.account.application.dto.response.AuthResponse;
import com.corepay.modules.account.application.service.AuthService;
import com.corepay.shared.security.JwtTokenProvider;
import com.corepay.shared.security.TokenBlacklistService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final TokenBlacklistService tokenBlacklistService;
    private final JwtTokenProvider tokenProvider;

    public AuthController(AuthService authService, TokenBlacklistService tokenBlacklistService, JwtTokenProvider tokenProvider) {
        this.authService = authService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.tokenProvider = tokenProvider;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refreshToken(request.getRefreshToken()));
    }

    @PostMapping("/setup-pin")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> setupPin(@Valid @RequestBody SetupPinRequest request) {
        String currentUserId = SecurityContextHolder.getContext().getAuthentication().getName();
        authService.setupPin(currentUserId, request.getPinCode());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/change-pin")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> changePin(@Valid @RequestBody ChangePinRequest request) {
        String currentUserId = SecurityContextHolder.getContext().getAuthentication().getName();
        authService.changePin(currentUserId, request.getCurrentPinCode(), request.getNewPinCode());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, @RequestBody(required = false) LogoutRequest logoutRequest) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            String token = bearerToken.substring(7);
            long expirationTime = tokenProvider.getExpirationDateFromJWT(token).getTime();
            tokenBlacklistService.addToBlacklist(token, expirationTime);
        }

        if (logoutRequest != null) {
            authService.revokeRefreshToken(logoutRequest.getRefreshToken());
        }
        return ResponseEntity.ok().build();
    }
}