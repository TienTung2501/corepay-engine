package com.corepay.modules.payment.application.service;

import com.corepay.modules.payment.domain.entity.PaymentOrder;
import com.corepay.modules.payment.domain.port.PaymentOrderRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class PaymentWebhookService {

    private static final Logger log = LoggerFactory.getLogger(PaymentWebhookService.class);

    private final PaymentOrderRepository paymentOrderRepository;
    private final ObjectMapper objectMapper;

    public PaymentWebhookService(PaymentOrderRepository paymentOrderRepository, ObjectMapper objectMapper) {
        this.paymentOrderRepository = paymentOrderRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void handleGatewayCallback(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            String paymentId = resolveText(root, "paymentId", "orderId", "id");
            String paymentStatus = resolveText(root, "status", "paymentStatus", "result");

            if (paymentId == null || paymentId.isBlank()) {
                throw new IllegalArgumentException("Webhook payload missing payment identifier");
            }
            if (paymentStatus == null || paymentStatus.isBlank()) {
                throw new IllegalArgumentException("Webhook payload missing payment status");
            }

            PaymentOrder order = paymentOrderRepository.findById(paymentId)
                    .orElseThrow(() -> new IllegalArgumentException("Payment order not found: " + paymentId));

            String normalizedStatus = paymentStatus.trim().toUpperCase(Locale.ROOT);
            switch (normalizedStatus) {
                case "SUCCESS", "COMPLETED", "PAID" -> {
                    boolean updated = paymentOrderRepository.transitionStatus(
                            paymentId,
                            PaymentOrder.PaymentStatus.PROCESSING,
                            PaymentOrder.PaymentStatus.SUCCESS
                    ) || paymentOrderRepository.transitionStatus(
                            paymentId,
                            PaymentOrder.PaymentStatus.INIT,
                            PaymentOrder.PaymentStatus.SUCCESS
                    );
                    if (!updated) {
                        log.info("Skip SUCCESS webhook for payment {} because current status is {}", paymentId, order.getStatus());
                    }
                }
                case "FAILED", "FAIL", "CANCELLED" -> {
                    boolean updated = paymentOrderRepository.transitionStatus(
                            paymentId,
                            PaymentOrder.PaymentStatus.PROCESSING,
                            PaymentOrder.PaymentStatus.FAILED
                    ) || paymentOrderRepository.transitionStatus(
                            paymentId,
                            PaymentOrder.PaymentStatus.INIT,
                            PaymentOrder.PaymentStatus.FAILED
                    );
                    if (!updated) {
                        log.info("Skip FAILED webhook for payment {} because current status is {}", paymentId, order.getStatus());
                    }
                }
                case "PROCESSING", "PENDING" -> {
                    boolean updated = paymentOrderRepository.transitionStatus(
                            paymentId,
                            PaymentOrder.PaymentStatus.INIT,
                            PaymentOrder.PaymentStatus.PROCESSING
                    );
                    if (!updated) {
                        log.info("Skip PROCESSING webhook for payment {} because current status is {}", paymentId, order.getStatus());
                    }
                }
                default -> log.warn("Unsupported webhook status '{}' for payment {}", paymentStatus, paymentId);
            }
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid webhook payload", ex);
        }
    }

    private String resolveText(JsonNode root, String... fieldCandidates) {
        for (String field : fieldCandidates) {
            JsonNode value = root.get(field);
            if (value != null && !value.isNull()) {
                return value.asText();
            }
        }
        return null;
    }
}
