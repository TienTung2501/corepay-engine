package com.corepay.modules.payment.application.service;

import com.corepay.modules.payment.domain.entity.PaymentOrder;
import com.corepay.modules.payment.domain.port.PaymentOrderRepository;
import com.corepay.modules.wallet.application.service.TransferMoneyService;
import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentOrderRepository paymentRepository;

    @Mock
    private TransferMoneyService transferService;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private AsyncBillingProcessor asyncBillingProcessor;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void shouldCreateProcessingOrderAndTriggerAsyncBilling_whenPayBillSucceeds() {
        // Arrange
        String currentUserId = "user-1";
        String walletId = "wallet-1";
        String provider = "EVN";
        String billCode = "BILL-001";
        BigDecimal amount = new BigDecimal("120000");

        Wallet wallet = new Wallet(walletId, currentUserId, new BigDecimal("500000"), "VND", 0L);
        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));
        when(paymentRepository.existsByBillCodeAndStatus(billCode, PaymentOrder.PaymentStatus.SUCCESS.name())).thenReturn(false);

        List<PaymentOrder.PaymentStatus> persistedStatuses = new ArrayList<>();
        when(paymentRepository.save(any(PaymentOrder.class))).thenAnswer(invocation -> {
            PaymentOrder order = invocation.getArgument(0);
            persistedStatuses.add(order.getStatus());
            return order;
        });

        // Act
        PaymentOrder result = paymentService.payBill(currentUserId, walletId, provider, billCode, amount);

        // Assert
        assertThat(result.getStatus()).isEqualTo(PaymentOrder.PaymentStatus.PROCESSING);
        assertThat(persistedStatuses).containsExactly(PaymentOrder.PaymentStatus.INIT, PaymentOrder.PaymentStatus.PROCESSING);
        verify(paymentRepository, times(2)).save(any(PaymentOrder.class));
        verify(transferService).systemTransfer(walletId, "SYSTEM_WALLET", amount);
        verify(asyncBillingProcessor).processExternalBillingAsync(eq(result.getId()), eq(walletId), eq(provider), eq(billCode), eq(amount));
    }

    @Test
    void shouldMarkOrderFailedAndThrowRuntimeException_whenHoldBalanceFails() {
        // Arrange
        String currentUserId = "user-1";
        String walletId = "wallet-1";
        String provider = "EVN";
        String billCode = "BILL-002";
        BigDecimal amount = new BigDecimal("900000");

        Wallet wallet = new Wallet(walletId, currentUserId, new BigDecimal("100000"), "VND", 0L);
        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));
        when(paymentRepository.existsByBillCodeAndStatus(billCode, PaymentOrder.PaymentStatus.SUCCESS.name())).thenReturn(false);

        List<PaymentOrder.PaymentStatus> persistedStatuses = new ArrayList<>();
        when(paymentRepository.save(any(PaymentOrder.class))).thenAnswer(invocation -> {
            PaymentOrder order = invocation.getArgument(0);
            persistedStatuses.add(order.getStatus());
            return order;
        });

        doThrow(new RuntimeException("debit failed"))
                .when(transferService)
                .systemTransfer(walletId, "SYSTEM_WALLET", amount);

        // Act + Assert
        assertThatThrownBy(() -> paymentService.payBill(currentUserId, walletId, provider, billCode, amount))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Insufficient funds or wallet error");

        assertThat(persistedStatuses).containsExactly(PaymentOrder.PaymentStatus.INIT, PaymentOrder.PaymentStatus.FAILED);
        verify(paymentRepository, times(2)).save(any(PaymentOrder.class));
        verify(asyncBillingProcessor, never()).processExternalBillingAsync(any(), any(), any(), any(), any());
    }

    @Test
    void shouldThrowException_whenBillWasAlreadyPaidBefore() {
        // Arrange
        String currentUserId = "user-1";
        String walletId = "wallet-1";
        String provider = "EVN";
        String billCode = "BILL-003";
        BigDecimal amount = new BigDecimal("50000");

        Wallet wallet = new Wallet(walletId, currentUserId, new BigDecimal("500000"), "VND", 0L);
        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));
        when(paymentRepository.existsByBillCodeAndStatus(billCode, PaymentOrder.PaymentStatus.SUCCESS.name())).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> paymentService.payBill(currentUserId, walletId, provider, billCode, amount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Hoa don nay da duoc thanh toan thanh cong truoc do");

        verify(paymentRepository, never()).save(any(PaymentOrder.class));
        verify(transferService, never()).systemTransfer(any(), any(), any());
        verify(asyncBillingProcessor, never()).processExternalBillingAsync(any(), any(), any(), any(), any());
    }
}
