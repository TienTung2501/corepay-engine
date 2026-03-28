package com.corepay.modules.wallet.application.service;

import com.corepay.modules.account.domain.entity.User;
import com.corepay.modules.account.domain.port.UserRepository;
import com.corepay.modules.wallet.domain.entity.TransactionHistory;
import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.exception.InsufficientBalanceException;
import com.corepay.modules.wallet.domain.port.TransactionHistoryRepository;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import com.corepay.shared.util.TimeOrderedIdGenerator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class TransferMoneyService {

    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionHistoryRepository transactionHistoryRepository;

    public TransferMoneyService(WalletRepository walletRepository,
                                UserRepository userRepository,
                                PasswordEncoder passwordEncoder,
                                TransactionHistoryRepository transactionHistoryRepository) {
        this.walletRepository = walletRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.transactionHistoryRepository = transactionHistoryRepository;
    }

    @Transactional
    public void transfer(String currentUserId, String fromWalletId, String toWalletId, BigDecimal amount, String pinCode) {       
        if (fromWalletId.equals(toWalletId)) {
            throw new IllegalArgumentException("Cannot transfer to the same wallet");
        }

        // 1. Validate PIN Hash bằng PasswordEncoder
        User owner = userRepository.findById(currentUserId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Match BCrypt (Tránh check text thuần)
        if (owner.getPinHash() == null || !passwordEncoder.matches(pinCode, owner.getPinHash())) {
            throw new IllegalArgumentException("Invalid Transaction PIN");
        }

        // 2. Chống Deadlock & Pessimistic Lock
        Wallet fromWallet;
        Wallet toWallet;

        if (fromWalletId.compareTo(toWalletId) < 0) {
            fromWallet = walletRepository.findByIdForUpdate(fromWalletId).orElseThrow();
            toWallet = walletRepository.findByIdForUpdate(toWalletId).orElseThrow();
        } else {
            toWallet = walletRepository.findByIdForUpdate(toWalletId).orElseThrow();
            fromWallet = walletRepository.findByIdForUpdate(fromWalletId).orElseThrow();
        }

        if (!fromWallet.getUserId().equals(currentUserId)) {
            throw new SecurityException("Unauthorized: You do not own this wallet");
        }

        if (!fromWallet.getCurrency().equals(toWallet.getCurrency())) {
            throw new IllegalArgumentException("Khong the chuyen tien giua hai vi khac loai tien te!");
        }

        // 3. Thực thi dao dịch
        fromWallet.withdraw(amount);
        toWallet.deposit(amount);

        // 4. Lưu kết quả
        walletRepository.save(fromWallet);
        walletRepository.save(toWallet);

        saveTransactionHistory(
            fromWalletId,
            toWalletId,
            amount,
            "TRANSFER-" + TimeOrderedIdGenerator.nextId()
        );
    }

    @Transactional
    public void systemTransfer(String fromWalletId, String toWalletId, BigDecimal amount) {
        systemTransfer(
            fromWalletId,
            toWalletId,
            amount,
            "SYSTEM_TRANSFER-" + TimeOrderedIdGenerator.nextId()
        );
    }

    @Transactional
    public void systemTransfer(String fromWalletId,
                               String toWalletId,
                               BigDecimal amount,
                               String referenceKey) {
        if (fromWalletId.equals(toWalletId)) {
            throw new IllegalArgumentException("Cannot transfer to the same wallet");
        }

        Wallet fromWallet = walletRepository.findById(fromWalletId)
                .orElseThrow(() -> new IllegalArgumentException("Source wallet not found"));
        Wallet toWallet = walletRepository.findById(toWalletId)
                .orElseThrow(() -> new IllegalArgumentException("Destination wallet not found"));

        if (!fromWallet.getCurrency().equals(toWallet.getCurrency())) {
            throw new IllegalArgumentException("Khong the chuyen tien giua hai vi khac loai tien te!");
        }

        boolean debited = walletRepository.debitIfSufficient(fromWalletId, amount);
        if (!debited) {
            throw new InsufficientBalanceException("Insufficient balance");
        }

        boolean credited = walletRepository.credit(toWalletId, amount);
        if (!credited) {
            throw new IllegalStateException("Destination wallet not found during credit phase");
        }

        saveTransactionHistory(fromWalletId, toWalletId, amount, referenceKey);
    }

    private void saveTransactionHistory(String sourceWalletId,
                                        String targetWalletId,
                                        BigDecimal amount,
                                        String referenceKey) {
        TransactionHistory history = TransactionHistory.transferWithReference(
                sourceWalletId,
                targetWalletId,
                amount,
                referenceKey
        );
        transactionHistoryRepository.save(history);
    }
}