package com.corepay.modules.loyalty.infrastructure.persistence.adapter;

import com.corepay.modules.loyalty.domain.port.LoyaltyEventIdempotencyRepository;
import com.corepay.modules.loyalty.infrastructure.persistence.entity.LoyaltyProcessedEventJpaEntity;
import com.corepay.modules.loyalty.infrastructure.persistence.repository.SpringDataLoyaltyProcessedEventRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class LoyaltyEventIdempotencyPersistenceAdapter implements LoyaltyEventIdempotencyRepository {

    private final SpringDataLoyaltyProcessedEventRepository repository;

    public LoyaltyEventIdempotencyPersistenceAdapter(SpringDataLoyaltyProcessedEventRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean markProcessed(String paymentId, String userId) {
        LoyaltyProcessedEventJpaEntity event = new LoyaltyProcessedEventJpaEntity();
        event.setPaymentId(paymentId);
        event.setUserId(userId);

        try {
            repository.save(event);
            return true;
        } catch (DataIntegrityViolationException duplicate) {
            return false;
        }
    }
}
