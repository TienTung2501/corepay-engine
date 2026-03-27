package com.corepay.modules.payment.infrastructure.client;

import com.corepay.modules.payment.domain.port.BillingClientPort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Component;

@Component
public class ExternalBillingClient implements BillingClientPort {

    @Override
    @CircuitBreaker(name = "paymentService", fallbackMethod = "fallbackPayBill")
    public boolean payBill(String provider, String billCode) {
        if ("EVN".equals(provider) && "ERROR".equals(billCode)) {
            throw new RuntimeException("External System Error");
        }
        return true;
    }

    public boolean fallbackPayBill(String provider, String billCode, Exception ex) {
        System.err.println("Circuit Breaker opened for provider: " + provider + ". Error: " + ex.getMessage());
        return false;
    }
}