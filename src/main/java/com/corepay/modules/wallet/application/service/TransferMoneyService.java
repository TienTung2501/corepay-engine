package com.corepay.modules.wallet.application.service;

import com.corepay.modules.account.domain.entity.User;
import com.corepay.modules.account.domain.port.UserRepository;
import com.corepay.modules.wallet.domain.entity.TransactionHistory;
import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.port.TransactionHistoryRepository;
import com.corepay.modules.wallet.domain.port.WalletRepository;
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

        // 1. Kiểm tra ownership
        Wallet fromWalletCheck = walletRepository.findById(fromWalletId)
                .orElseThrow(() -> new IllegalArgumentException("Source wallet not found"));

        if (!fromWalletCheck.getUserId().equals(currentUserId)) {
            throw new SecurityException("Unauthorized: You do not own this wallet");
        }

        // 2. Validate PIN Hash bằng PasswordEncoder
        User owner = userRepository.findById(currentUserId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Match BCrypt (Tránh check text thuần)
        if (owner.getPinHash() == null || !passwordEncoder.matches(pinCode, owner.getPinHash())) {
            throw new IllegalArgumentException("Invalid Transaction PIN");
        }

        // 3. Chống Deadlock & Pessimistic Lock
        Wallet fromWallet;
        Wallet toWallet;

        if (fromWalletId.compareTo(toWalletId) < 0) {
            fromWallet = walletRepository.findByIdForUpdate(fromWalletId).orElseThrow();
            toWallet = walletRepository.findByIdForUpdate(toWalletId).orElseThrow();
        } else {
            toWallet = walletRepository.findByIdForUpdate(toWalletId).orElseThrow();
            fromWallet = walletRepository.findByIdForUpdate(fromWalletId).orElseThrow();
        }

        if (!fromWallet.getCurrency().equals(toWallet.getCurrency())) {
            throw new IllegalArgumentException("Khong the chuyen tien giua hai vi khac loai tien te!");
        }

        // 4. Thực thi dao dịch
        fromWallet.withdraw(amount);
        toWallet.deposit(amount);

        // 5. Lưu kết quả
        walletRepository.save(fromWallet);
        walletRepository.save(toWallet);

        saveTransactionHistory(fromWalletId, toWalletId, amount, "TRANSFER");
    }

    @Transactional
    public void systemTransfer(String fromWalletId, String toWalletId, BigDecimal amount) {
        if (fromWalletId.equals(toWalletId)) {
            throw new IllegalArgumentException("Cannot transfer to the same wallet");
        }

        Wallet fromWallet;
        Wallet toWallet;

        if (fromWalletId.compareTo(toWalletId) < 0) {
            fromWallet = walletRepository.findByIdForUpdate(fromWalletId).orElseThrow();
            toWallet = walletRepository.findByIdForUpdate(toWalletId).orElseThrow();
        } else {
            toWallet = walletRepository.findByIdForUpdate(toWalletId).orElseThrow();
            fromWallet = walletRepository.findByIdForUpdate(fromWalletId).orElseThrow();
        }

        if (!fromWallet.getCurrency().equals(toWallet.getCurrency())) {
            throw new IllegalArgumentException("Khong the chuyen tien giua hai vi khac loai tien te!");
        }

        fromWallet.withdraw(amount);
        toWallet.deposit(amount);

        walletRepository.save(fromWallet);
        walletRepository.save(toWallet);

        saveTransactionHistory(fromWalletId, toWalletId, amount, "SYSTEM_TRANSFER");
    }

    private void saveTransactionHistory(String sourceWalletId, String targetWalletId, BigDecimal amount, String referencePrefix) {
        TransactionHistory history = TransactionHistory.transfer(sourceWalletId, targetWalletId, amount, referencePrefix);
        transactionHistoryRepository.save(history);
    }
}