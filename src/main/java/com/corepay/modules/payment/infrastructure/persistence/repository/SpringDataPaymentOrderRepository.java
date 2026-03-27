package com.corepay.modules.payment.infrastructure.persistence.repository;

import com.corepay.modules.payment.infrastructure.persistence.entity.PaymentOrderJpaEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SpringDataPaymentOrderRepository extends JpaRepository<PaymentOrderJpaEntity, String> {
	boolean existsByBillCodeAndStatus(String billCode, String status);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("UPDATE PaymentOrderJpaEntity p SET p.status = :toStatus WHERE p.id = :orderId AND p.status = :fromStatus")
	int transitionStatus(@Param("orderId") String orderId,
	                     @Param("fromStatus") String fromStatus,
	                     @Param("toStatus") String toStatus);

	List<PaymentOrderJpaEntity> findByStatusAndCreatedAtBeforeOrderByCreatedAtAsc(String status,
	                                                                              LocalDateTime createdBefore,
	                                                                              Pageable pageable);
}