package com.corepay.modules.payment.application.service;

import com.corepay.modules.payment.domain.entity.PaymentOrder;
import com.corepay.modules.payment.domain.port.PaymentOrderRepository;
import com.corepay.modules.wallet.application.service.TransferMoneyService;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import com.corepay.shared.util.TimeOrderedIdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentOrderRepository paymentRepository;
    private final TransferMoneyService transferService; // Thuc hien lock so du
    private final WalletRepository walletRepository;
    private final AsyncBillingProcessor asyncBillingProcessor; // Luong xu ly background

    public PaymentService(PaymentOrderRepository paymentRepository,
                          TransferMoneyService transferService,
                          WalletRepository walletRepository,
                          AsyncBillingProcessor asyncBillingProcessor) {
        this.paymentRepository = paymentRepository;
        this.transferService = transferService;
        this.walletRepository = walletRepository;
        this.asyncBillingProcessor = asyncBillingProcessor;
    }

    /**
     * PHAN REAL-TIME: Tra ket qua ngay lap tuc cho User (Rat nhanh, duoi 100ms)
     */
    @Transactional
    public PaymentOrder payBill(String currentUserId, String walletId, String provider, String billCode, BigDecimal amount) {
        log.info("[REAL-TIME HTTP] Xac nhan yeu cau thanh toan: Wallet={}, Provider={}, Amount={}", walletId, provider, amount);

        boolean isOwner = walletRepository.findById(walletId)
                .map(wallet -> wallet.getUserId().equals(currentUserId))
                .orElse(false);
        if (!isOwner) {
            throw new SecurityException("Unauthorized wallet access");
        }

        if (paymentRepository.existsByBillCodeAndStatus(billCode, PaymentOrder.PaymentStatus.SUCCESS.name())) {
            throw new IllegalArgumentException("Hoa don nay da duoc thanh toan thanh cong truoc do");
        }
        
        // 1. Tao don hang trang thai INIT
        PaymentOrder order = PaymentOrder.create(
            TimeOrderedIdGenerator.nextId(),
                walletId,
                provider,
                billCode,
                amount
        );
        paymentRepository.save(order);

        // 2. Chuyen tien tu Vi KH sang Vi He Thong de TAM GIU TIEN (Hold Balance)
        try {
            log.info("Tam giu so du (Lock Balance) trong vi khach hang...");
            transferService.systemTransfer(walletId, "SYSTEM_WALLET", amount);
            order.markAsProcessing(); // Trang thai PROCESSING
            paymentRepository.save(order);
        } catch (Exception e) {
            log.error("Tam giu so du that bai! Khong du tien.", e);
            order.markAsFailed();
            paymentRepository.save(order);
            throw new RuntimeException("Insufficient funds or wallet error", e);
        }

        // 3. Day viec goi API nha cung cap (cham chap) vao hang doi hoac Job nen
        log.info("Ban giao yeu cau goi API nha cung cap cho Background Job...");
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    asyncBillingProcessor.processExternalBillingAsync(order.getId(), walletId, provider, billCode, amount);
                }
            });
        } else {
            asyncBillingProcessor.processExternalBillingAsync(order.getId(), walletId, provider, billCode, amount);
        }

        // Bao ket qua luon cho khach la "He thong da ghi nhan va dang tien hanh xu ly"
        return order; 
    }
}