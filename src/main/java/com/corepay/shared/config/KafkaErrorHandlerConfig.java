package com.corepay.shared.config;

import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

@Configuration
public class KafkaErrorHandlerConfig {

    @Bean
    public CommonErrorHandler kafkaCommonErrorHandler(
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${app.kafka.dlt-topic:payment-events-dlt}") String dltTopic,
            @Value("${app.kafka.dlt-max-retries:4}") int maxRetries,
            @Value("${app.kafka.dlt-initial-backoff-ms:1000}") long initialBackoffMs,
            @Value("${app.kafka.dlt-max-backoff-ms:10000}") long maxBackoffMs,
            @Value("${app.kafka.dlt-backoff-multiplier:2.0}") double backoffMultiplier) {

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, ex) -> new TopicPartition(dltTopic, record.partition())
        );

        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(Math.max(1, maxRetries));
        backOff.setInitialInterval(initialBackoffMs);
        backOff.setMultiplier(backoffMultiplier);
        backOff.setMaxInterval(maxBackoffMs);

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.addNotRetryableExceptions(IllegalArgumentException.class);
        return errorHandler;
    }
}
