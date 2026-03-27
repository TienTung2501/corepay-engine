package com.corepay.modules.payment.infrastructure.scheduler;

import com.corepay.modules.payment.domain.entity.PaymentOrder;
import com.corepay.modules.payment.domain.port.PaymentOrderRepository;
import com.corepay.modules.wallet.application.service.TransferMoneyService;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class StaleProcessingPaymentRecoveryJob {

    private static final Logger log = LoggerFactory.getLogger(StaleProcessingPaymentRecoveryJob.class);

    private final PaymentOrderRepository paymentOrderRepository;
    private final TransferMoneyService transferMoneyService;
    private final int processingTimeoutMinutes;
    private final int batchSize;

    public StaleProcessingPaymentRecoveryJob(PaymentOrderRepository paymentOrderRepository,
                                            TransferMoneyService transferMoneyService,
                                            @Value("${app.payment.processing-timeout-minutes:30}") int processingTimeoutMinutes,
                                            @Value("${app.payment.recovery-batch-size:100}") int batchSize) {
        this.paymentOrderRepository = paymentOrderRepository;
        this.transferMoneyService = transferMoneyService;
        this.processingTimeoutMinutes = processingTimeoutMinutes;
        this.batchSize = batchSize;
    }

    @Scheduled(cron = "${app.payment.processing-timeout-cron:0 */10 * * * ?}", zone = "${app.timezone:Asia/Ho_Chi_Minh}")
    @SchedulerLock(name = "StaleProcessingPaymentRecoveryJob", lockAtLeastFor = "10s", lockAtMostFor = "5m")
    public void recoverStaleProcessingPayments() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(processingTimeoutMinutes);
        List<PaymentOrder> staleOrders = paymentOrderRepository.findStaleProcessingOrders(cutoff, batchSize);

        if (staleOrders.isEmpty()) {
            return;
        }

        log.warn("Found {} stale PROCESSING payment orders created before {}", staleOrders.size(), cutoff);
        for (PaymentOrder order : staleOrders) {
            recoverSingleOrder(order);
        }
    }

    private void recoverSingleOrder(PaymentOrder order) {
        boolean claimed = paymentOrderRepository.transitionStatus(
                order.getId(),
                PaymentOrder.PaymentStatus.PROCESSING,
                PaymentOrder.PaymentStatus.FAILED
        );
        if (!claimed) {
            return;
        }

        try {
            transferMoneyService.systemTransfer("SYSTEM_WALLET", order.getWalletId(), order.getAmount());
            log.info("Recovered stale payment order {} and refunded {}", order.getId(), order.getWalletId());
        } catch (Exception ex) {
            log.error("Recovered stale order {} but refund failed. Manual intervention required.", order.getId(), ex);
        }
    }
}
