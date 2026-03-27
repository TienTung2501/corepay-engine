package com.corepay.modules.account.infrastructure.persistence.adapter;

import com.corepay.modules.account.domain.entity.RefreshToken;
import com.corepay.modules.account.domain.port.RefreshTokenRepository;
import com.corepay.modules.account.infrastructure.persistence.entity.RefreshTokenJpaEntity;
import com.corepay.modules.account.infrastructure.persistence.repository.SpringDataRefreshTokenRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public class RefreshTokenPersistenceAdapter implements RefreshTokenRepository {

    private final SpringDataRefreshTokenRepository repository;

    public RefreshTokenPersistenceAdapter(SpringDataRefreshTokenRepository repository) {
        this.repository = repository;
    }

    @Override
    public RefreshToken save(RefreshToken refreshToken) {
        RefreshTokenJpaEntity entity = new RefreshTokenJpaEntity();
        entity.setToken(refreshToken.getToken());
        entity.setUserId(refreshToken.getUserId());
        entity.setExpiryDate(refreshToken.getExpiryDate());

        RefreshTokenJpaEntity saved = repository.save(entity);
        return new RefreshToken(saved.getToken(), saved.getUserId(), saved.getExpiryDate());
    }

    @Override
    public Optional<RefreshToken> findByToken(String token) {
        return repository.findByToken(token)
                .map(entity -> new RefreshToken(entity.getToken(), entity.getUserId(), entity.getExpiryDate()));
    }

    @Override
    public void deleteByToken(String token) {
        repository.deleteByToken(token);
    }

    @Override
    public void deleteByUserId(String userId) {
        repository.deleteByUserId(userId);
    }

    @Override
    public long deleteByExpiryDateBefore(Instant expiryDate) {
        return repository.deleteByExpiryDateBefore(expiryDate);
    }
}
