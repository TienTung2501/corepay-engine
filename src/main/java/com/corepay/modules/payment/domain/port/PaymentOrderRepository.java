package com.corepay.modules.payment.domain.port;

import com.corepay.modules.payment.domain.entity.PaymentOrder;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentOrderRepository {
    PaymentOrder save(PaymentOrder paymentOrder);
    Optional<PaymentOrder> findById(String id);
    boolean existsByBillCodeAndStatus(String billCode, String status);
    boolean transitionStatus(String orderId, PaymentOrder.PaymentStatus from, PaymentOrder.PaymentStatus to);
    List<PaymentOrder> findStaleProcessingOrders(Instant createdBefore, int limit);
}