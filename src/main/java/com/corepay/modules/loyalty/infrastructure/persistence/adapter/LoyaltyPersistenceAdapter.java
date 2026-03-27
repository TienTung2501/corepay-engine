package com.corepay.modules.loyalty.infrastructure.persistence.adapter;

import com.corepay.modules.loyalty.domain.entity.LoyaltyAccount;
import com.corepay.modules.loyalty.domain.port.LoyaltyAccountRepository;
import com.corepay.modules.loyalty.infrastructure.mapper.LoyaltyMapper;
import com.corepay.modules.loyalty.infrastructure.persistence.repository.SpringDataLoyaltyRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class LoyaltyPersistenceAdapter implements LoyaltyAccountRepository {

    private final SpringDataLoyaltyRepository repository;
    private final LoyaltyMapper mapper;

    public LoyaltyPersistenceAdapter(SpringDataLoyaltyRepository repository, LoyaltyMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public LoyaltyAccount save(LoyaltyAccount account) {
        var entity = mapper.toEntity(account);
        var savedEntity = repository.save(entity);
        return mapper.toDomain(savedEntity);
    }

    @Override
    public Optional<LoyaltyAccount> findByUserId(String userId) {
        return repository.findByUserId(userId).map(mapper::toDomain);
    }

    @Override
    public Optional<LoyaltyAccount> findByUserIdForUpdate(String userId) {
        return repository.findByUserIdForUpdate(userId).map(mapper::toDomain);
    }
}