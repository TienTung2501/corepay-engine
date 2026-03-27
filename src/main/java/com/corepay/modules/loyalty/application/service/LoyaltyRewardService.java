package com.corepay.modules.loyalty.application.service;

import com.corepay.modules.loyalty.domain.entity.LoyaltyAccount;
import com.corepay.modules.loyalty.domain.port.LoyaltyAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class LoyaltyRewardService {

    private static final Logger log = LoggerFactory.getLogger(LoyaltyRewardService.class);
    private final LoyaltyAccountRepository repository;

    // Ty le quy doi: 10,000 VND = 1 diem
    private static final BigDecimal EARN_RATE = new BigDecimal("10000");

    public LoyaltyRewardService(LoyaltyAccountRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void addPointsFromPayment(String userId, String paymentId, BigDecimal amount) {
        log.info("Consumer bat dau tinh toan diem thuong cho Giao dich thanh toan: {}", paymentId);

        int pointsToEarn = amount.divide(EARN_RATE, java.math.RoundingMode.DOWN).intValue();

        if (pointsToEarn <= 0) {
            log.info("Thanh toan qua nho de duoc nhan diem (Toi thieu 10k VND). Amount={}", amount);
            return;
        }

        LoyaltyAccount account = repository.findByUserIdForUpdate(userId)
                .orElseGet(() -> LoyaltyAccount.create(UUID.randomUUID().toString(), userId));

        account.addPoints(pointsToEarn);
        repository.save(account);

        log.info("Da cong thanh cong {} diem vao tai khoan Loyalty cho User {} tu giao dich Payment {}", pointsToEarn, userId, paymentId);
    }
}