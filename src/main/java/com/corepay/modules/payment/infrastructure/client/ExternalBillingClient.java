package com.corepay.modules.payment.infrastructure.client;

import com.corepay.modules.payment.domain.port.BillingClientPort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Component
public class ExternalBillingClient implements BillingClientPort {

    private static final Logger log = LoggerFactory.getLogger(ExternalBillingClient.class);

    private final RestTemplate restTemplate;
    private final String externalBillingBaseUrl;

    public ExternalBillingClient(RestTemplateBuilder restTemplateBuilder,
                                 @Value("${app.payment.external-billing.url:http://localhost:8089}") String externalBillingBaseUrl) {
        this.restTemplate = restTemplateBuilder.build();
        this.externalBillingBaseUrl = externalBillingBaseUrl;
    }

    @Override
    @CircuitBreaker(name = "paymentService", fallbackMethod = "fallbackPayBill")
    @Retryable(
        retryFor = { Exception.class },
        maxAttemptsExpression = "${app.payment.external-billing.max-retry-attempts:3}",
        backoff = @Backoff(
            delayExpression = "${app.payment.external-billing.initial-retry-delay-ms:1000}",
            multiplierExpression = "${app.payment.external-billing.retry-backoff-multiplier:2.0}",
            maxDelayExpression = "${app.payment.external-billing.max-retry-delay-ms:15000}"
        )
    )
    public boolean payBill(String provider, String billCode) {
        URI uri = UriComponentsBuilder.fromHttpUrl(externalBillingBaseUrl)
                .path("/external-billing/pay")
                .queryParam("provider", provider)
                .queryParam("billCode", billCode)
                .build(true)
                .toUri();

        try {
            restTemplate.postForLocation(uri, null);
            return true;
        } catch (RestClientException ex) {
            throw new IllegalStateException(
                    "External billing call failed for provider=%s, billCode=%s".formatted(provider, billCode),
                    ex
            );
        }
    }

    public boolean fallbackPayBill(String provider, String billCode, Exception ex) {
        log.warn("Circuit Breaker fallback for provider={}, billCode={}: {}", provider, billCode, ex.getMessage());
        return false;
    }
}