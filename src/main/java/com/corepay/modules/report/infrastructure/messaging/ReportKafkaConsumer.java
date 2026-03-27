package com.corepay.modules.report.infrastructure.messaging;

import com.corepay.modules.report.application.service.ReportService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;

@Component
public class ReportKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReportKafkaConsumer.class);
    private final ReportService reportService;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    public ReportKafkaConsumer(ReportService reportService, ObjectMapper objectMapper, StringRedisTemplate redisTemplate) {
        this.reportService = reportService;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    @KafkaListener(topics = "payment-events", groupId = "report-group")
    public void consume(String payload) {
        final JsonNode node;
        final String paymentId;
        final BigDecimal amount;

        try {
            node = objectMapper.readTree(payload);

            JsonNode paymentIdNode = node.get("paymentId");
            if (paymentIdNode == null || paymentIdNode.asText().isBlank()) {
                log.warn("Skip report event because paymentId is missing: {}", payload);
                return;
            }
            paymentId = paymentIdNode.asText();

            JsonNode amountNode = node.get("amount");
            if (amountNode == null || amountNode.asText().isBlank()) {
                log.warn("Skip report event because amount is missing. paymentId={}", paymentId);
                return;
            }

            amount = new BigDecimal(amountNode.asText());
        } catch (Exception parseError) {
            // Poison-pill protection: malformed payload should not block the consumer group.
            log.warn("Skip invalid report payload: {}", payload);
            return;
        }

        String eventId = "report:processed_payment:" + paymentId;
        Boolean isFirstTime = redisTemplate.opsForValue().setIfAbsent(eventId, "PROCESSING", Duration.ofMinutes(5));

        if (Boolean.FALSE.equals(isFirstTime)) {
            log.info("Skip duplicate report event for paymentId={}", paymentId);
            return;
        }

        try {
            reportService.processNewTransaction(amount);
            redisTemplate.opsForValue().set(eventId, "DONE", Duration.ofDays(7));
        } catch (Exception e) {
            redisTemplate.delete(eventId);
            log.error("Loi doi soat, da xoa Redis key de retry: {}", eventId, e);
            throw e;
        }
    }
}