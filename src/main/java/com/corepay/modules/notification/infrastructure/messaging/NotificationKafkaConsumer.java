package com.corepay.modules.notification.infrastructure.messaging;

import com.corepay.shared.event.PaymentCompletedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class NotificationKafkaConsumer {
    private static final Logger log = LoggerFactory.getLogger(NotificationKafkaConsumer.class);
    private static final String KEY_PREFIX = "notification:processed_payment:";
    private static final Duration PROCESSING_TTL = Duration.ofMinutes(15);
    private static final Duration DONE_TTL = Duration.ofDays(7);

    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    public NotificationKafkaConsumer(SimpMessagingTemplate messagingTemplate,
                                     ObjectMapper objectMapper,
                                     StringRedisTemplate redisTemplate) {
        this.messagingTemplate = messagingTemplate;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    @KafkaListener(topics = "payment-events", groupId = "notification-group")
    public void consumePaymentEvent(String rawMessage) {
        final PaymentCompletedEvent event;
        try {
            event = objectMapper.readValue(rawMessage, PaymentCompletedEvent.class);
        } catch (Exception parseError) {
            // Poison-pill protection: skip malformed payload and continue consumption.
            log.warn("Bo qua payment-event khong hop le: {}", rawMessage);
            return;
        }

        if (event.getPaymentId() == null || event.getPaymentId().isBlank()) {
            log.warn("Bo qua thong bao vi event thieu paymentId: {}", rawMessage);
            return;
        }

        String eventId = KEY_PREFIX + event.getPaymentId();
        Boolean firstTime = redisTemplate.opsForValue().setIfAbsent(eventId, "PROCESSING", PROCESSING_TTL);
        if (Boolean.FALSE.equals(firstTime)) {
            log.info("Bo qua thong bao trung lap cho paymentId={}", event.getPaymentId());
            return;
        }

        String targetUserId = event.getUserId();
        if (targetUserId == null || targetUserId.isBlank()) {
            // Non-retriable payload: mark done to prevent endless reprocessing.
            redisTemplate.opsForValue().set(eventId, "DONE", DONE_TTL);
            log.warn("Bo qua thong bao vi event thieu userId. paymentId={}", event.getPaymentId());
            return;
        }

        log.info("[TING TING] Ban WebSocket toi User: {} | Noi dung: So du bien dong {} cho giao dich {}",
                 targetUserId,
                 event.getAmount(),
                 event.getPaymentId());

        String destination = "/queue/notifications";
        String message = String.format("TING TING! Bien dong so du: %s. Giao dich: %s",
                                       event.getAmount(), event.getPaymentId());

        try {
            // Push Real-time
            messagingTemplate.convertAndSendToUser(
                    targetUserId,
                    destination,
                    message
            );
            redisTemplate.opsForValue().set(eventId, "DONE", DONE_TTL);
        } catch (Exception ex) {
            // Allow retry only when delivery really failed.
            redisTemplate.delete(eventId);
            throw ex;
        }
    }
}