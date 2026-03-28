package com.corepay.modules.wallet.application.service;

import com.corepay.modules.account.domain.entity.User;
import com.corepay.modules.account.domain.port.UserRepository;
import com.corepay.modules.wallet.domain.entity.TransactionHistory;
import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.exception.InsufficientBalanceException;
import com.corepay.modules.wallet.domain.port.TransactionHistoryRepository;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferMoneyServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TransactionHistoryRepository transactionHistoryRepository;

    @InjectMocks
    private TransferMoneyService transferMoneyService;

    @Test
    void shouldTransferSuccessfully_whenInputIsValid() {
        // Arrange
        String currentUserId = "user-1";
        String fromWalletId = "wallet-1";
        String toWalletId = "wallet-2";
        BigDecimal amount = new BigDecimal("150.00");
        String pinCode = "123456";

        Wallet fromWallet = spy(new Wallet(fromWalletId, currentUserId, new BigDecimal("500.00"), "VND", 0L));
        Wallet toWallet = spy(new Wallet(toWalletId, "user-2", new BigDecimal("100.00"), "VND", 0L));

        User owner = User.create(currentUserId, "alice", "password-hash");
        owner.updatePinHash("pin-hash");

        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(owner));
        when(passwordEncoder.matches(pinCode, "pin-hash")).thenReturn(true);
        when(walletRepository.findByIdForUpdate(fromWalletId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdForUpdate(toWalletId)).thenReturn(Optional.of(toWallet));

        // Act
        transferMoneyService.transfer(currentUserId, fromWalletId, toWalletId, amount, pinCode);

        // Assert
        verify(fromWallet).withdraw(amount);
        verify(toWallet).deposit(amount);
        verify(walletRepository, times(2)).save(any(Wallet.class));
        verify(walletRepository).save(fromWallet);
        verify(walletRepository).save(toWallet);
        verify(transactionHistoryRepository).save(any(TransactionHistory.class));
    }

    @Test
    void shouldThrowException_whenTransferToSameWallet() {
        // Arrange
        String walletId = "wallet-1";

        // Act + Assert
        assertThatThrownBy(() -> transferMoneyService.transfer("user-1", walletId, walletId, BigDecimal.TEN, "123456"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot transfer to the same wallet");

        verifyNoInteractions(walletRepository, userRepository, passwordEncoder, transactionHistoryRepository);
    }

    @Test
    void shouldThrowSecurityException_whenCurrentUserDoesNotOwnSourceWallet() {
        // Arrange
        String currentUserId = "user-1";
        String fromWalletId = "wallet-1";
        String toWalletId = "wallet-2";

        User owner = User.create(currentUserId, "alice", "password-hash");
        owner.updatePinHash("pin-hash");

        Wallet sourceWallet = new Wallet(fromWalletId, "another-user", new BigDecimal("500.00"), "VND", 0L);
        Wallet destinationWallet = new Wallet(toWalletId, "user-2", new BigDecimal("100.00"), "VND", 0L);

        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(owner));
        when(passwordEncoder.matches("123456", "pin-hash")).thenReturn(true);
        when(walletRepository.findByIdForUpdate(fromWalletId)).thenReturn(Optional.of(sourceWallet));
        when(walletRepository.findByIdForUpdate(toWalletId)).thenReturn(Optional.of(destinationWallet));

        // Act + Assert
        assertThatThrownBy(() -> transferMoneyService.transfer(currentUserId, fromWalletId, toWalletId, BigDecimal.ONE, "123456"))
                .isInstanceOf(SecurityException.class)
                .hasMessage("Unauthorized: You do not own this wallet");

        verify(userRepository).findById(currentUserId);
        verify(transactionHistoryRepository, never()).save(any());
    }

    @Test
    void shouldThrowException_whenPinCodeIsInvalid() {
        // Arrange
        String currentUserId = "user-1";
        String fromWalletId = "wallet-1";
        String toWalletId = "wallet-2";

        User owner = User.create(currentUserId, "alice", "password-hash");
        owner.updatePinHash("pin-hash");

        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(owner));
        when(passwordEncoder.matches("000000", "pin-hash")).thenReturn(false);

        // Act + Assert
        assertThatThrownBy(() -> transferMoneyService.transfer(currentUserId, fromWalletId, toWalletId, BigDecimal.TEN, "000000"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid Transaction PIN");

        verify(walletRepository, never()).findByIdForUpdate(any());
        verify(transactionHistoryRepository, never()).save(any());
    }

    @Test
    void shouldThrowException_whenWalletCurrenciesDoNotMatch() {
        // Arrange
        String currentUserId = "user-1";
        String fromWalletId = "wallet-1";
        String toWalletId = "wallet-2";

        Wallet fromWallet = new Wallet(fromWalletId, currentUserId, new BigDecimal("500.00"), "VND", 0L);
        Wallet toWallet = new Wallet(toWalletId, "user-2", new BigDecimal("100.00"), "USD", 0L);

        User owner = User.create(currentUserId, "alice", "password-hash");
        owner.updatePinHash("pin-hash");

        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(owner));
        when(passwordEncoder.matches("123456", "pin-hash")).thenReturn(true);
        when(walletRepository.findByIdForUpdate(fromWalletId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdForUpdate(toWalletId)).thenReturn(Optional.of(toWallet));

        // Act + Assert
        assertThatThrownBy(() -> transferMoneyService.transfer(currentUserId, fromWalletId, toWalletId, BigDecimal.TEN, "123456"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Khong the chuyen tien giua hai vi khac loai tien te!");

        verify(walletRepository, never()).save(any());
        verify(transactionHistoryRepository, never()).save(any());
    }

    @Test
    void shouldThrowInsufficientBalanceException_whenSourceBalanceIsNotEnough() {
        // Arrange
        String currentUserId = "user-1";
        String fromWalletId = "wallet-1";
        String toWalletId = "wallet-2";
        BigDecimal amount = new BigDecimal("300.00");

        Wallet fromWallet = new Wallet(fromWalletId, currentUserId, new BigDecimal("200.00"), "VND", 0L);
        Wallet toWallet = new Wallet(toWalletId, "user-2", new BigDecimal("100.00"), "VND", 0L);

        User owner = User.create(currentUserId, "alice", "password-hash");
        owner.updatePinHash("pin-hash");

        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(owner));
        when(passwordEncoder.matches("123456", "pin-hash")).thenReturn(true);
        when(walletRepository.findByIdForUpdate(fromWalletId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdForUpdate(toWalletId)).thenReturn(Optional.of(toWallet));

        // Act + Assert
        assertThatThrownBy(() -> transferMoneyService.transfer(currentUserId, fromWalletId, toWalletId, amount, "123456"))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessage("Insufficient balance");

        verify(walletRepository, never()).save(any());
        verify(transactionHistoryRepository, never()).save(any());
    }

    @Test
    void shouldTransferSuccessfully_whenSystemTransferIsValid() {
        // Arrange
        String fromWalletId = "wallet-1";
        String toWalletId = "wallet-2";
        BigDecimal amount = new BigDecimal("50.00");

        Wallet fromWallet = new Wallet(fromWalletId, "system", new BigDecimal("500.00"), "VND", 0L);
        Wallet toWallet = new Wallet(toWalletId, "user-2", new BigDecimal("100.00"), "VND", 0L);

        when(walletRepository.findById(fromWalletId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findById(toWalletId)).thenReturn(Optional.of(toWallet));
        when(walletRepository.debitIfSufficient(fromWalletId, amount)).thenReturn(true);
        when(walletRepository.credit(toWalletId, amount)).thenReturn(true);

        // Act
        transferMoneyService.systemTransfer(fromWalletId, toWalletId, amount);

        // Assert
        verify(walletRepository).debitIfSufficient(fromWalletId, amount);
        verify(walletRepository).credit(toWalletId, amount);
        verify(transactionHistoryRepository).save(any(TransactionHistory.class));
    }

    @Test
    void shouldThrowException_whenSystemTransferToSameWallet() {
        // Arrange
        String walletId = "wallet-1";

        // Act + Assert
        assertThatThrownBy(() -> transferMoneyService.systemTransfer(walletId, walletId, BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot transfer to the same wallet");
    }

    @Test
    void shouldThrowException_whenSystemTransferCurrenciesDoNotMatch() {
        // Arrange
        String fromWalletId = "wallet-1";
        String toWalletId = "wallet-2";

        Wallet fromWallet = new Wallet(fromWalletId, "system", new BigDecimal("500.00"), "VND", 0L);
        Wallet toWallet = new Wallet(toWalletId, "user-2", new BigDecimal("100.00"), "USD", 0L);

        when(walletRepository.findById(fromWalletId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findById(toWalletId)).thenReturn(Optional.of(toWallet));

        // Act + Assert
        assertThatThrownBy(() -> transferMoneyService.systemTransfer(fromWalletId, toWalletId, BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Khong the chuyen tien giua hai vi khac loai tien te!");

        verify(walletRepository, never()).debitIfSufficient(any(), any());
        verify(walletRepository, never()).credit(any(), any());
    }

    @Test
    void shouldThrowInsufficientBalanceException_whenSystemTransferDebitFails() {
        // Arrange
        String fromWalletId = "wallet-1";
        String toWalletId = "wallet-2";
        BigDecimal amount = new BigDecimal("700.00");

        Wallet fromWallet = new Wallet(fromWalletId, "system", new BigDecimal("100.00"), "VND", 0L);
        Wallet toWallet = new Wallet(toWalletId, "user-2", new BigDecimal("100.00"), "VND", 0L);

        when(walletRepository.findById(fromWalletId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findById(toWalletId)).thenReturn(Optional.of(toWallet));
        when(walletRepository.debitIfSufficient(fromWalletId, amount)).thenReturn(false);

        // Act + Assert
        assertThatThrownBy(() -> transferMoneyService.systemTransfer(fromWalletId, toWalletId, amount))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessage("Insufficient balance");

        verify(walletRepository, never()).credit(any(), any());
        verify(transactionHistoryRepository, never()).save(any());
    }

    @Test
    void shouldThrowException_whenSystemTransferCreditFails() {
        // Arrange
        String fromWalletId = "wallet-1";
        String toWalletId = "wallet-2";
        BigDecimal amount = new BigDecimal("10.00");

        Wallet fromWallet = new Wallet(fromWalletId, "system", new BigDecimal("100.00"), "VND", 0L);
        Wallet toWallet = new Wallet(toWalletId, "user-2", new BigDecimal("100.00"), "VND", 0L);

        when(walletRepository.findById(fromWalletId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findById(toWalletId)).thenReturn(Optional.of(toWallet));
        when(walletRepository.debitIfSufficient(fromWalletId, amount)).thenReturn(true);
        when(walletRepository.credit(toWalletId, amount)).thenReturn(false);

        // Act + Assert
        assertThatThrownBy(() -> transferMoneyService.systemTransfer(fromWalletId, toWalletId, amount))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Destination wallet not found during credit phase");

        verify(transactionHistoryRepository, never()).save(any());
    }
}
