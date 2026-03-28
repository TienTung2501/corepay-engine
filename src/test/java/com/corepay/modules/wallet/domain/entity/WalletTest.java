package com.corepay.modules.wallet.domain.entity;

import com.corepay.modules.wallet.domain.exception.InsufficientBalanceException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletTest {

	@Test
	void shouldIncreaseBalance_whenDepositAmountIsValid() {
		// Arrange
		Wallet wallet = Wallet.create("wallet-1", "user-1", "VND");

		// Act
		wallet.deposit(new BigDecimal("150.00"));

		// Assert
		assertThat(wallet.getBalance()).isEqualByComparingTo("150.00");
	}

	@Test
	void shouldThrowException_whenDepositAmountIsZero() {
		// Arrange
		Wallet wallet = Wallet.create("wallet-1", "user-1", "VND");

		// Act + Assert
		assertThatThrownBy(() -> wallet.deposit(BigDecimal.ZERO))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Deposit amount must be greater than 0");
	}

	@Test
	void shouldThrowException_whenDepositAmountIsNegative() {
		// Arrange
		Wallet wallet = Wallet.create("wallet-1", "user-1", "VND");

		// Act + Assert
		assertThatThrownBy(() -> wallet.deposit(new BigDecimal("-1")))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Deposit amount must be greater than 0");
	}

	@Test
	void shouldThrowException_whenDepositAmountIsNull() {
		// Arrange
		Wallet wallet = Wallet.create("wallet-1", "user-1", "VND");

		// Act + Assert
		assertThatThrownBy(() -> wallet.deposit(null))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Deposit amount must be greater than 0");
	}

	@Test
	void shouldDecreaseBalance_whenWithdrawAmountIsValid() {
		// Arrange
		Wallet wallet = new Wallet("wallet-1", "user-1", new BigDecimal("200.00"), "VND", 0L);

		// Act
		wallet.withdraw(new BigDecimal("75.00"));

		// Assert
		assertThat(wallet.getBalance()).isEqualByComparingTo("125.00");
	}

	@Test
	void shouldThrowException_whenWithdrawAmountExceedsBalance() {
		// Arrange
		Wallet wallet = new Wallet("wallet-1", "user-1", new BigDecimal("100.00"), "VND", 0L);

		// Act + Assert
		assertThatThrownBy(() -> wallet.withdraw(new BigDecimal("100.01")))
				.isInstanceOf(InsufficientBalanceException.class)
				.hasMessage("Insufficient balance");
	}

	@Test
	void shouldThrowException_whenWithdrawAmountIsZero() {
		// Arrange
		Wallet wallet = new Wallet("wallet-1", "user-1", new BigDecimal("100.00"), "VND", 0L);

		// Act + Assert
		assertThatThrownBy(() -> wallet.withdraw(BigDecimal.ZERO))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Withdrawal amount must be greater than 0");
	}

	@Test
	void shouldThrowException_whenWithdrawAmountIsNull() {
		// Arrange
		Wallet wallet = new Wallet("wallet-1", "user-1", new BigDecimal("100.00"), "VND", 0L);

		// Act + Assert
		assertThatThrownBy(() -> wallet.withdraw(null))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Withdrawal amount must be greater than 0");
	}
}
