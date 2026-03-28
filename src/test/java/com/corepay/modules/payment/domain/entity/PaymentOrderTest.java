package com.corepay.modules.payment.domain.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentOrderTest {

	@Test
	void shouldPopulateCoreFields_whenOrderIsCreated() {
		// Arrange + Act
		PaymentOrder order = PaymentOrder.create("order-1", "wallet-1", "EVN", "BILL-001", new BigDecimal("100000"));

		// Assert
		assertThat(order.getId()).isEqualTo("order-1");
		assertThat(order.getWalletId()).isEqualTo("wallet-1");
		assertThat(order.getProvider()).isEqualTo("EVN");
		assertThat(order.getBillCode()).isEqualTo("BILL-001");
		assertThat(order.getAmount()).isEqualByComparingTo("100000");
		assertThat(order.getCreatedAt()).isNotNull();
	}

	@Test
	void shouldInitializeWithInitStatus_whenOrderIsCreated() {
		// Arrange + Act
		PaymentOrder order = PaymentOrder.create("order-1", "wallet-1", "EVN", "BILL-001", new BigDecimal("100000"));

		// Assert
		assertThat(order.getStatus()).isEqualTo(PaymentOrder.PaymentStatus.INIT);
	}

	@Test
	void shouldMarkAsProcessing_whenMarkAsProcessingIsCalled() {
		// Arrange
		PaymentOrder order = PaymentOrder.create("order-1", "wallet-1", "EVN", "BILL-001", new BigDecimal("100000"));

		// Act
		order.markAsProcessing();

		// Assert
		assertThat(order.getStatus()).isEqualTo(PaymentOrder.PaymentStatus.PROCESSING);
	}

	@Test
	void shouldMarkAsSuccess_whenMarkAsSuccessIsCalledFromAnyState() {
		// Arrange
		PaymentOrder order = new PaymentOrder(
				"order-1",
				"wallet-1",
				"EVN",
				"BILL-001",
				new BigDecimal("100000"),
				PaymentOrder.PaymentStatus.FAILED
		);

		// Act
		order.markAsSuccess();

		// Assert
		assertThat(order.getStatus()).isEqualTo(PaymentOrder.PaymentStatus.SUCCESS);
	}

	@Test
	void shouldMarkAsFailed_whenMarkAsFailedIsCalledFromAnyState() {
		// Arrange
		PaymentOrder order = new PaymentOrder(
				"order-1",
				"wallet-1",
				"EVN",
				"BILL-001",
				new BigDecimal("100000"),
				PaymentOrder.PaymentStatus.SUCCESS
		);

		// Act
		order.markAsFailed();

		// Assert
		assertThat(order.getStatus()).isEqualTo(PaymentOrder.PaymentStatus.FAILED);
	}
}
