package com.corepay.modules.payment.infrastructure.scheduler;

import com.corepay.modules.payment.domain.entity.OutboxEvent;
import com.corepay.modules.payment.domain.port.OutboxRepository;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Component
public class OutboxEventProcessor {

    private static final Logger log = LoggerFactory.getLogger(OutboxEventProcessor.class);
    private static final int OUTBOX_BATCH_SIZE = 100;
    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final long kafkaSendTimeoutMs;

    public OutboxEventProcessor(OutboxRepository outboxRepository,
                                KafkaTemplate<String, String> kafkaTemplate,
                                @Value("${app.kafka.outbox-send-timeout-ms:5000}") long kafkaSendTimeoutMs) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaSendTimeoutMs = kafkaSendTimeoutMs;
    }

    // Runs every 5 seconds
    @Scheduled(fixedDelay = 5000)
    @SchedulerLock(name = "OutboxEventProcessor_processOutboxEvents", lockAtLeastFor = "2s", lockAtMostFor = "4s")
    public void processOutboxEvents() {
        List<OutboxEvent> pendingEvents = outboxRepository.findPendingEvents(OUTBOX_BATCH_SIZE);

        if (pendingEvents.isEmpty()) {
            return;
        }

        List<OutboxEvent> publishedEvents = Collections.synchronizedList(new ArrayList<>());
        List<CompletableFuture<Void>> publishTasks = new ArrayList<>(pendingEvents.size());

        for (OutboxEvent event : pendingEvents) {
            CompletableFuture<Void> task = kafkaTemplate.send("payment-events", event.getAggregateId(), event.getPayload())
                    .orTimeout(kafkaSendTimeoutMs, TimeUnit.MILLISECONDS)
                    .thenAccept(result -> {
                        event.markAsPublished();
                        publishedEvents.add(event);
                        log.info("Published outbox event {} successfully", event.getId());
                    })
                    .exceptionally(ex -> {
                        log.error("Failed to publish outbox event {}", event.getId(), ex);
                        return null;
                    });

            publishTasks.add(task);
        }

        CompletableFuture.allOf(publishTasks.toArray(new CompletableFuture[0])).join();

        if (!publishedEvents.isEmpty()) {
            outboxRepository.saveAll(publishedEvents);
        }
    }
}