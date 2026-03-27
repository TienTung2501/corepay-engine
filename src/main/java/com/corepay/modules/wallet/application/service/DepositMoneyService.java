package com.corepay.modules.wallet.application.service;

import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.entity.TransactionHistory;
import com.corepay.modules.wallet.domain.port.TransactionHistoryRepository;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class DepositMoneyService {

    private final WalletRepository walletRepository;
    private final TransactionHistoryRepository transactionHistoryRepository;

    public DepositMoneyService(WalletRepository walletRepository,
                               TransactionHistoryRepository transactionHistoryRepository) {
        this.walletRepository = walletRepository;
        this.transactionHistoryRepository = transactionHistoryRepository;
    }

    @Transactional
    public void deposit(String walletId, BigDecimal amount) {
        Wallet wallet = walletRepository.findByIdForUpdate(walletId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found"));

        wallet.deposit(amount);
        walletRepository.save(wallet);

        TransactionHistory history = TransactionHistory.deposit(walletId, amount);
        transactionHistoryRepository.save(history);
    }
}