package com.corepay.modules.loyalty.infrastructure.messaging.consumer;

import com.corepay.modules.loyalty.application.service.LoyaltyRewardService;
import com.corepay.shared.event.PaymentCompletedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class PaymentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);
    private final LoyaltyRewardService loyaltyRewardService;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    public PaymentEventConsumer(LoyaltyRewardService loyaltyRewardService, ObjectMapper objectMapper, StringRedisTemplate redisTemplate) {
        this.loyaltyRewardService = loyaltyRewardService;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    @KafkaListener(topics = "payment-events", groupId = "${app.kafka.consumer-groups.loyalty:loyalty-group}")
    public void consume(String message) {
        final PaymentCompletedEvent event;
        try {
            log.info("Received message from payment-events: {}", message);
            event = objectMapper.readValue(message, PaymentCompletedEvent.class);
        } catch (Exception parseError) {
            // Poison-pill protection: skip malformed payload and continue consumption.
            log.warn("Skip invalid loyalty event payload: {}", message);
            return;
        }

        try {
            if (event.getPaymentId() == null || event.getPaymentId().isBlank()) {
                log.warn("Skip loyalty event because paymentId is missing: {}", message);
                return;
            }

            String loyaltyUserId = event.getUserId();
            if (loyaltyUserId == null || loyaltyUserId.isBlank()) {
                // Backward-compatibility for old payloads that did not include userId.
                loyaltyUserId = event.getWalletId();
            }

            // Mark PROCESSING first. Only mark DONE after business logic succeeds.
            String eventId = "loyalty:processed_payment:" + event.getPaymentId();
            Boolean isFirstTime = redisTemplate.opsForValue().setIfAbsent(eventId, "PROCESSING", Duration.ofMinutes(5));
            
            if (Boolean.TRUE.equals(isFirstTime)) {
                try {
                    loyaltyRewardService.addPointsFromPayment(loyaltyUserId, event.getPaymentId(), event.getAmount());
                    redisTemplate.opsForValue().set(eventId, "DONE", Duration.ofDays(7));
                } catch (Exception e) {
                    redisTemplate.delete(eventId);
                    log.error("Loi cong diem, da xoa Redis key de retry: {}", eventId, e);
                    throw e;
                }
            } else {
                log.info("Bo qua, giao dich {} da duoc cong diem truoc do", event.getPaymentId());
            }

        } catch (Exception e) {
            log.error("Error processing payment event: {}", message, e);
            throw new RuntimeException("Failed to process loyalty payment event", e);
        }
    }
}