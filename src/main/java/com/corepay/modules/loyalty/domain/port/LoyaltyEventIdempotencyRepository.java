package com.corepay.modules.loyalty.domain.port;

public interface LoyaltyEventIdempotencyRepository {
    boolean markProcessed(String paymentId, String userId);
}
