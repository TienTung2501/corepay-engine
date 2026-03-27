package com.corepay.modules.payment.domain.port;

import com.corepay.modules.payment.domain.entity.OutboxEvent;
import java.util.List;

public interface OutboxRepository {
    void save(OutboxEvent outboxEvent);
    List<OutboxEvent> findPendingEvents(int limit);
}