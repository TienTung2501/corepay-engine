package com.corepay.modules.payment.application.service;

import com.corepay.modules.payment.domain.entity.OutboxEvent;
import com.corepay.modules.payment.domain.entity.PaymentOrder;
import com.corepay.modules.payment.domain.port.BillingClientPort;
import com.corepay.modules.payment.domain.port.OutboxRepository;
import com.corepay.modules.payment.domain.port.PaymentOrderRepository;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import com.corepay.modules.wallet.application.service.TransferMoneyService;
import com.corepay.shared.event.PaymentCompletedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class AsyncBillingProcessor {

    private static final Logger log = LoggerFactory.getLogger(AsyncBillingProcessor.class);

    private final PaymentOrderRepository paymentRepository;
    private final OutboxRepository outboxRepository;
    private final BillingClientPort externalBillingClient;
    private final TransferMoneyService transferService;
    private final WalletRepository walletRepository;
    private final ObjectMapper objectMapper;

    public AsyncBillingProcessor(PaymentOrderRepository paymentRepository,
                                 OutboxRepository outboxRepository,
                                 BillingClientPort externalBillingClient,
                                 TransferMoneyService transferService,
                                 WalletRepository walletRepository,
                                 ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.outboxRepository = outboxRepository;
        this.externalBillingClient = externalBillingClient;
        this.transferService = transferService;
        this.walletRepository = walletRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * NON-REAL-TIME PART: Runs on a separate thread pool.
     */
    @Async
    public void processExternalBillingAsync(String orderId, String walletId, String provider, String billCode, BigDecimal amount) {
        log.info("[BACKGROUND JOB] Dang goi sang {} de thanh toan ma {}...", provider, billCode);

        boolean isSuccess;
        try {
            // This call can take 5-10 seconds to wait for partner API. It should not hold DB transaction.
            isSuccess = externalBillingClient.payBill(provider, billCode);
        } catch (Exception e) {
            log.error("[BACKGROUND JOB] Loi mat ket noi mang voi {}", provider, e);
            isSuccess = false;
        }

        // 2. Chuyen sang mot method khac de update DB rat nhanh
        handleBillingResult(orderId, walletId, amount, isSuccess);
    }
    
    @Transactional
    public void handleBillingResult(String orderId, String walletId, BigDecimal amount, boolean isSuccess) {
        if (isSuccess) {
            boolean transitioned = paymentRepository.transitionStatus(
                    orderId,
                    PaymentOrder.PaymentStatus.PROCESSING,
                    PaymentOrder.PaymentStatus.SUCCESS
            );
            if (!transitioned) {
                log.warn("[BACKGROUND JOB] Bo qua ket qua SUCCESS vi order {} khong con o trang thai PROCESSING.", orderId);
                return;
            }

            log.info("[BACKGROUND JOB] Hoan tat thanh toan. Cap nhat Order SUCCESS.");

            try {
                String userId = walletRepository.findById(walletId)
                        .map(wallet -> wallet.getUserId())
                        .orElse(null);

                PaymentCompletedEvent event = new PaymentCompletedEvent(orderId, walletId, userId, amount);
                String payload = objectMapper.writeValueAsString(event);

                OutboxEvent outboxEvent = new OutboxEvent(
                        UUID.randomUUID().toString(),
                        "PAYMENT_ORDER",
                        orderId,
                        "PaymentCompletedEvent",
                        payload
                );
                outboxRepository.save(outboxEvent);
            } catch (JsonProcessingException e) {
                log.error("Loi parse Outbox", e);
            }
        } else {
            boolean transitioned = paymentRepository.transitionStatus(
                    orderId,
                    PaymentOrder.PaymentStatus.PROCESSING,
                    PaymentOrder.PaymentStatus.FAILED
            );
            if (!transitioned) {
                log.warn("[BACKGROUND JOB] Bo qua refund vi order {} khong con o trang thai PROCESSING.", orderId);
                return;
            }

            log.warn("[BACKGROUND JOB] Thanh toan That Bai. Bat dau REFUND...");
            try {
                // Refund back to customer wallet
                transferService.systemTransfer("SYSTEM_WALLET", walletId, amount);
                log.info("[BACKGROUND JOB] Da refund {} VND tra lai vi {}", amount, walletId);
            } catch (Exception refundError) {
                log.error("[BACKGROUND JOB] Refund that bai cho order {}. Can can thiep thu cong.", orderId, refundError);
            }
        }
    }
}