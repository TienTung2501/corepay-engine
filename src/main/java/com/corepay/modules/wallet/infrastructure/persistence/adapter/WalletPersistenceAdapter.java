package com.corepay.modules.wallet.infrastructure.persistence.adapter;

import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import com.corepay.modules.wallet.infrastructure.mapper.WalletMapper;
import com.corepay.modules.wallet.infrastructure.persistence.repository.SpringDataWalletRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public class WalletPersistenceAdapter implements WalletRepository {

    private final SpringDataWalletRepository repository;
    private final WalletMapper mapper;

    public WalletPersistenceAdapter(SpringDataWalletRepository repository, WalletMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Wallet save(Wallet wallet) {
        var entity = mapper.toEntity(wallet);
        var savedEntity = repository.save(entity);
        return mapper.toDomain(savedEntity);
    }

    @Override
    public Optional<Wallet> findById(String id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Wallet> findByUserId(String userId) {
        return repository.findByUserId(userId).map(mapper::toDomain);
    }

    @Override
    public Optional<Wallet> findByIdForUpdate(String id) {
        return repository.findByIdForUpdate(id).map(mapper::toDomain);
    }

    @Override
    public boolean debitIfSufficient(String walletId, BigDecimal amount) {
        return repository.debitIfSufficient(walletId, amount) > 0;
    }

    @Override
    public boolean credit(String walletId, BigDecimal amount) {
        return repository.credit(walletId, amount) > 0;
    }
}