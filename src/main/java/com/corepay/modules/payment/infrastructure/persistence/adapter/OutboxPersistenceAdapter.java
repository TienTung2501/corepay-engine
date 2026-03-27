package com.corepay.modules.payment.infrastructure.persistence.adapter;

import com.corepay.modules.payment.domain.entity.OutboxEvent;
import com.corepay.modules.payment.domain.port.OutboxRepository;
import com.corepay.modules.payment.infrastructure.persistence.entity.OutboxJpaEntity;
import com.corepay.modules.payment.infrastructure.persistence.repository.SpringDataOutboxRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Repository
public class OutboxPersistenceAdapter implements OutboxRepository {

    private final SpringDataOutboxRepository repository;

    public OutboxPersistenceAdapter(SpringDataOutboxRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(OutboxEvent outboxEvent) {
        OutboxJpaEntity entity = new OutboxJpaEntity();
        entity.setId(outboxEvent.getId());
        entity.setAggregateType(outboxEvent.getAggregateType());
        entity.setAggregateId(outboxEvent.getAggregateId());
        entity.setEventType(outboxEvent.getEventType());
        entity.setPayload(outboxEvent.getPayload());
        entity.setStatus(outboxEvent.getStatus().name());
        entity.setCreatedAt(outboxEvent.getCreatedAt());

        repository.save(entity);
    }

    @Override
    public List<OutboxEvent> findPendingEvents(int limit) {
        return repository.findByStatusOrderByCreatedAtAsc(
                        OutboxEvent.OutboxStatus.PENDING.name(),
                        PageRequest.of(0, limit)
                )
                .stream()
                .map(entity -> {
                    OutboxEvent event = new OutboxEvent(
                        entity.getId(),
                        entity.getAggregateType(),
                        entity.getAggregateId(),
                        entity.getEventType(),
                        entity.getPayload()
                    );
                    return event;
                })
                .collect(Collectors.toList());
    }
}