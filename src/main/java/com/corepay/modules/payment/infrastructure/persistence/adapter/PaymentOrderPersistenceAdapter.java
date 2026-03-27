package com.corepay.modules.payment.infrastructure.persistence.adapter;

import com.corepay.modules.payment.domain.entity.PaymentOrder;
import com.corepay.modules.payment.domain.port.PaymentOrderRepository;
import com.corepay.modules.payment.infrastructure.mapper.PaymentOrderMapper;
import com.corepay.modules.payment.infrastructure.persistence.repository.SpringDataPaymentOrderRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class PaymentOrderPersistenceAdapter implements PaymentOrderRepository {

    private final SpringDataPaymentOrderRepository repository;
    private final PaymentOrderMapper mapper;

    public PaymentOrderPersistenceAdapter(SpringDataPaymentOrderRepository repository, PaymentOrderMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public PaymentOrder save(PaymentOrder paymentOrder) {
        var entity = mapper.toEntity(paymentOrder);
        var savedEntity = repository.save(entity);
        return mapper.toDomain(savedEntity);
    }

    @Override
    public Optional<PaymentOrder> findById(String id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public boolean existsByBillCodeAndStatus(String billCode, String status) {
        return repository.existsByBillCodeAndStatus(billCode, status);
    }

    @Override
    @Transactional
    public boolean transitionStatus(String orderId, PaymentOrder.PaymentStatus from, PaymentOrder.PaymentStatus to) {
        return repository.transitionStatus(orderId, from.name(), to.name()) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentOrder> findStaleProcessingOrders(LocalDateTime createdBefore, int limit) {
        int batchSize = Math.max(1, limit);
        return repository.findByStatusAndCreatedAtBeforeOrderByCreatedAtAsc(
                        PaymentOrder.PaymentStatus.PROCESSING.name(),
                        createdBefore,
                        PageRequest.of(0, batchSize)
                )
                .stream()
                .map(mapper::toDomain)
                .toList();
    }
}