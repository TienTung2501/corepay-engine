package com.corepay.modules.account.domain.port;

import com.corepay.modules.account.domain.entity.RefreshToken;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository {
    RefreshToken save(RefreshToken refreshToken);
    Optional<RefreshToken> findByToken(String token);
    void deleteByToken(String token);
    void deleteByUserId(String userId);
    long deleteByExpiryDateBefore(Instant expiryDate);
}
