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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-default");
        authService = new AuthService(userRepository, passwordEncoder, tokenProvider, eventPublisher, refreshTokenRepository);
    }

    @Test
    void shouldThrowException_whenRegisterUsernameAlreadyExists() {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setUsername(" Alice ");
        request.setPassword("Secret123");

        when(userRepository.existsByUsername("alice")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Username is already taken");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldReturnAuthResponseAndHashPassword_whenRegisterSucceeds() {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setUsername(" Alice ");
        request.setPassword("Secret123");

        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(tokenProvider.generateToken(anyString(), eq("ROLE_USER"))).thenReturn("jwt-token");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        AuthResponse response = authService.register(request);

        // Assert
        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(response.getUserId()).isNotBlank();

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getUsername()).isEqualTo("alice");
        assertThat(savedUser.getPasswordHash()).isEqualTo("hashed-password");

        verify(tokenProvider).generateToken(response.getUserId(), "ROLE_USER");

        ArgumentCaptor<UserRegisteredEvent> eventCaptor = ArgumentCaptor.forClass(UserRegisteredEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getUserId()).isEqualTo(response.getUserId());
    }

    @Test
    void shouldThrowException_whenLoginCredentialsAreInvalid() {
        // Arrange
        LoginRequest request = new LoginRequest();
        request.setUsername("alice");
        request.setPassword("wrong-password");

        User user = User.create("user-1", "alice", "stored-hash");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "stored-hash")).thenReturn(false);

        // Act + Assert
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid username or password");
    }

    @Test
    void shouldThrowException_whenLoginAccountIsLocked() {
        // Arrange
        LoginRequest request = new LoginRequest();
        request.setUsername("alice");
        request.setPassword("Secret123");

        User lockedUser = new User("user-1", "alice", "stored-hash", null, "ROLE_USER", User.UserStatus.LOCKED);
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(lockedUser));
        when(passwordEncoder.matches("Secret123", "stored-hash")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Account is not active");
    }

    @Test
    void shouldReturnAuthResponse_whenLoginSucceeds() {
        // Arrange
        LoginRequest request = new LoginRequest();
        request.setUsername("alice");
        request.setPassword("Secret123");

        User activeUser = User.create("user-1", "alice", "stored-hash");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("Secret123", "stored-hash")).thenReturn(true);
        when(tokenProvider.generateToken("user-1", "ROLE_USER")).thenReturn("jwt-token");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        AuthResponse response = authService.login(request);

        // Assert
        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(response.getUserId()).isEqualTo("user-1");
        verify(refreshTokenRepository).deleteByUserId("user-1");
    }

    @Test
    void shouldHashAndPersistPin_whenSetupPinSucceeds() {
        // Arrange
        User user = User.create("user-1", "alice", "password-hash");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("123456")).thenReturn("pin-hash");

        // Act
        authService.setupPin("user-1", "123456");

        // Assert
        assertThat(user.getPinHash()).isEqualTo("pin-hash");
        verify(userRepository).save(user);
    }

    @Test
    void shouldHashAndPersistPin_whenChangePinSucceeds() {
        // Arrange
        User user = new User("user-1", "alice", "password-hash", "old-pin-hash", "ROLE_USER", User.UserStatus.ACTIVE);
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("111111", "old-pin-hash")).thenReturn(true);
        when(passwordEncoder.encode("222222")).thenReturn("new-pin-hash");

        // Act
        authService.changePin("user-1", "111111", "222222");

        // Assert
        assertThat(user.getPinHash()).isEqualTo("new-pin-hash");
        verify(userRepository).save(user);
    }

    @Test
    void shouldThrowException_whenRefreshTokenIsInvalid() {
        // Arrange
        when(refreshTokenRepository.findByToken("invalid-token")).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> authService.refreshToken("invalid-token"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid refresh token");
    }

    @Test
    void shouldThrowExceptionAndDeleteToken_whenRefreshTokenIsExpired() {
        // Arrange
        RefreshToken expiredToken = RefreshToken.create("expired-token", "user-1", Instant.now().minusSeconds(10));
        when(refreshTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(expiredToken));

        // Act + Assert
        assertThatThrownBy(() -> authService.refreshToken("expired-token"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Refresh token was expired. Please make a new signin request");

        verify(refreshTokenRepository).deleteByToken("expired-token");
    }

    @Test
    void shouldReturnNewTokens_whenRefreshTokenIsValid() {
        // Arrange
        RefreshToken token = RefreshToken.create("valid-token", "user-1", Instant.now().plusSeconds(3600));
        User user = User.create("user-1", "alice", "stored-hash");

        when(refreshTokenRepository.findByToken("valid-token")).thenReturn(Optional.of(token));
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(tokenProvider.generateToken("user-1", "ROLE_USER")).thenReturn("new-jwt");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        AuthResponse response = authService.refreshToken("valid-token");

        // Assert
        assertThat(response.getToken()).isEqualTo("new-jwt");
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(response.getUserId()).isEqualTo("user-1");
        verify(refreshTokenRepository).deleteByToken("valid-token");
    }

    @Test
    void shouldThrowException_whenSetupPinIsAlreadySet() {
        // Arrange
        User user = new User("user-1", "alice", "password-hash", "existing-pin", "ROLE_USER", User.UserStatus.ACTIVE);
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));

        // Act + Assert
        assertThatThrownBy(() -> authService.setupPin("user-1", "123456"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Transaction PIN is already set");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldThrowException_whenChangePinCurrentPinIsIncorrect() {
        // Arrange
        User user = new User("user-1", "alice", "password-hash", "old-pin-hash", "ROLE_USER", User.UserStatus.ACTIVE);
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("111111", "old-pin-hash")).thenReturn(false);

        // Act + Assert
        assertThatThrownBy(() -> authService.changePin("user-1", "111111", "222222"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Current PIN is incorrect");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldThrowException_whenNewPinEqualsCurrentPin() {
        // Arrange
        User user = new User("user-1", "alice", "password-hash", "old-pin-hash", "ROLE_USER", User.UserStatus.ACTIVE);
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("111111", "old-pin-hash")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> authService.changePin("user-1", "111111", "111111"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("New PIN must be different from current PIN");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRevokeRefreshToken_whenTokenIsProvided() {
        // Arrange
        String token = "token-to-revoke";

        // Act
        authService.revokeRefreshToken(token);

        // Assert
        verify(refreshTokenRepository).deleteByToken(token);
    }

    @Test
    void shouldDoNothing_whenRevokeRefreshTokenWithBlankValue() {
        // Act
        authService.revokeRefreshToken(" ");

        // Assert
        verify(refreshTokenRepository, never()).deleteByToken(anyString());
    }
}
