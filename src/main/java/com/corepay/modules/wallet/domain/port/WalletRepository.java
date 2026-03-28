package com.corepay.modules.wallet.domain.port;

import com.corepay.modules.wallet.domain.entity.Wallet;

import java.math.BigDecimal;
import java.util.Optional;

public interface WalletRepository {
    Wallet save(Wallet wallet);
    Optional<Wallet> findById(String id);
    Optional<Wallet> findByUserId(String userId);
    Optional<Wallet> findByIdForUpdate(String id);
    boolean debitIfSufficient(String walletId, BigDecimal amount);
    boolean credit(String walletId, BigDecimal amount);
}
