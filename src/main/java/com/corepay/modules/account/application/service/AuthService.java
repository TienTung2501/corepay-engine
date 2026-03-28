package com.corepay.modules.account.application.service;

import com.corepay.modules.account.application.dto.request.LoginRequest;
import com.corepay.modules.account.application.dto.request.RegisterRequest;
import com.corepay.modules.account.application.dto.response.AuthResponse;
import com.corepay.modules.account.domain.entity.RefreshToken;
import com.corepay.modules.account.domain.entity.User;
import com.corepay.modules.account.domain.port.RefreshTokenRepository;
import com.corepay.modules.account.domain.port.UserRepository;
import com.corepay.shared.event.UserRegisteredEvent;
import com.corepay.shared.security.JwtTokenProvider;
import com.corepay.shared.util.TimeOrderedIdGenerator;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final ApplicationEventPublisher eventPublisher;
    private final RefreshTokenRepository refreshTokenRepository;
    private final String dummyPasswordHash;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider,
                       ApplicationEventPublisher eventPublisher,
                       RefreshTokenRepository refreshTokenRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.eventPublisher = eventPublisher;
        this.refreshTokenRepository = refreshTokenRepository;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedUsername = normalizeUsername(request.getUsername());
        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new IllegalArgumentException("Username is already taken");
        }

        String userId = TimeOrderedIdGenerator.nextId();
        User newUser = User.create(
                userId,
            normalizedUsername,
                passwordEncoder.encode(request.getPassword())
        );

        userRepository.save(newUser);
        eventPublisher.publishEvent(new UserRegisteredEvent(this, userId));

        String token = tokenProvider.generateToken(userId, newUser.getRole());
        String refreshToken = createAndSaveRefreshToken(userId);
        
        return new AuthResponse(token, refreshToken, userId);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedUsername = normalizeUsername(request.getUsername());
        User user = userRepository.findByUsername(normalizedUsername).orElse(null);

        String hashToCompare = user != null ? user.getPasswordHash() : dummyPasswordHash;
        boolean passwordMatches = passwordEncoder.matches(request.getPassword(), hashToCompare);
        if (user == null || !passwordMatches) {
            throw new IllegalArgumentException("Invalid username or password");
        }

        if (user.getStatus() != User.UserStatus.ACTIVE) {
            throw new IllegalStateException("Account is not active");
        }

        // Generate Access Token
        String token = tokenProvider.generateToken(user.getId(), user.getRole());
        
        // Remove old refresh tokens (optional, keeps only 1 active session)
        refreshTokenRepository.deleteByUserId(user.getId());
        
        // Create new Refresh Token
        String refreshToken = createAndSaveRefreshToken(user.getId());
        
        return new AuthResponse(token, refreshToken, user.getId());
    }
    
    @Transactional
    public AuthResponse refreshToken(String refreshTokenStr) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(refreshTokenStr)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));
        
        if (refreshToken.getExpiryDate().compareTo(Instant.now()) < 0) {
            refreshTokenRepository.deleteByToken(refreshTokenStr);
            throw new IllegalArgumentException("Refresh token was expired. Please make a new signin request");
        }
        
        User user = userRepository.findById(refreshToken.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getStatus() != User.UserStatus.ACTIVE) {
            throw new IllegalStateException("Account is not active");
        }

        refreshTokenRepository.deleteByToken(refreshTokenStr);
                
        String newToken = tokenProvider.generateToken(user.getId(), user.getRole());
        String newRefreshToken = createAndSaveRefreshToken(user.getId());
        return new AuthResponse(newToken, newRefreshToken, user.getId());
    }

    @Transactional
    public void setupPin(String userId, String pinCode) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getPinHash() != null && !user.getPinHash().isBlank()) {
            throw new IllegalStateException("Transaction PIN is already set");
        }

        user.updatePinHash(passwordEncoder.encode(pinCode));
        userRepository.save(user);
    }

    @Transactional
    public void changePin(String userId, String currentPinCode, String newPinCode) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getPinHash() == null || user.getPinHash().isBlank()) {
            throw new IllegalStateException("Transaction PIN is not set");
        }

        if (!passwordEncoder.matches(currentPinCode, user.getPinHash())) {
            throw new IllegalArgumentException("Current PIN is incorrect");
        }

        if (currentPinCode.equals(newPinCode)) {
            throw new IllegalArgumentException("New PIN must be different from current PIN");
        }

        user.updatePinHash(passwordEncoder.encode(newPinCode));
        userRepository.save(user);
    }

    @Transactional
    public void revokeRefreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.deleteByToken(refreshToken);
    }

    private String createAndSaveRefreshToken(String userId) {
        RefreshToken refreshToken = RefreshToken.create(
                TimeOrderedIdGenerator.nextId(),
                userId,
                Instant.now().plusMillis(2592000000L)
        );
        return refreshTokenRepository.save(refreshToken).getToken();
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}