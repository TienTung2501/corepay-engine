package com.corepay.modules.payment.application.service;

import com.corepay.modules.payment.domain.entity.OutboxEvent;
import com.corepay.modules.payment.domain.entity.PaymentOrder;
import com.corepay.modules.payment.domain.port.BillingClientPort;
import com.corepay.modules.payment.domain.port.OutboxRepository;
import com.corepay.modules.payment.domain.port.PaymentOrderRepository;
import com.corepay.modules.wallet.application.service.TransferMoneyService;
import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsyncBillingProcessorTest {

    @Mock
    private PaymentOrderRepository paymentRepository;

    @Mock
    private OutboxRepository outboxRepository;

    @Mock
    private BillingClientPort externalBillingClient;

    @Mock
    private TransferMoneyService transferService;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private ObjectMapper objectMapper;

    private AsyncBillingProcessor asyncBillingProcessor;

    @BeforeEach
    void setUp() {
        asyncBillingProcessor = new AsyncBillingProcessor(
                paymentRepository,
                outboxRepository,
                externalBillingClient,
                transferService,
                walletRepository,
                objectMapper,
                3,
                1000,
                2.0,
                15000
        );
    }

    @Test
    void shouldSaveOutboxEvent_whenBillingResultIsSuccess() throws Exception {
        // Arrange
        String orderId = "order-1";
        String walletId = "wallet-1";
        BigDecimal amount = new BigDecimal("120000");

        Wallet wallet = new Wallet(walletId, "user-1", new BigDecimal("500000"), "VND", 0L);
        when(paymentRepository.transitionStatus(orderId, PaymentOrder.PaymentStatus.PROCESSING, PaymentOrder.PaymentStatus.SUCCESS))
                .thenReturn(true);
        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"paymentId\":\"order-1\"}");

        // Act
        asyncBillingProcessor.handleBillingResult(orderId, walletId, amount, true);

        // Assert
        ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepository).save(outboxCaptor.capture());

        OutboxEvent savedEvent = outboxCaptor.getValue();
        assertThat(savedEvent.getAggregateType()).isEqualTo("PAYMENT_ORDER");
        assertThat(savedEvent.getAggregateId()).isEqualTo(orderId);
        assertThat(savedEvent.getEventType()).isEqualTo("PaymentCompletedEvent");
        assertThat(savedEvent.getPayload()).contains("order-1");

        verify(transferService, never()).systemTransfer(any(), any(), any(), any());
    }

    @Test
    void shouldRefundWithReferenceAndSkipOutbox_whenBillingResultIsFailure() {
        // Arrange
        String orderId = "order-2";
        String walletId = "wallet-2";
        BigDecimal amount = new BigDecimal("250000");

        when(paymentRepository.transitionStatus(orderId, PaymentOrder.PaymentStatus.PROCESSING, PaymentOrder.PaymentStatus.FAILED))
                .thenReturn(true);

        // Act
        asyncBillingProcessor.handleBillingResult(orderId, walletId, amount, false);

        // Assert
        verify(transferService).systemTransfer(
                eq("SYSTEM_WALLET"),
                eq(walletId),
                eq(amount),
                eq("REFUND-" + orderId)
        );
        verify(outboxRepository, never()).save(any(OutboxEvent.class));
    }
}
