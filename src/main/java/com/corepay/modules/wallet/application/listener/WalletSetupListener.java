package com.corepay.modules.wallet.application.listener;

import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import com.corepay.shared.event.UserRegisteredEvent;
import com.corepay.shared.util.TimeOrderedIdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class WalletSetupListener {

    private static final Logger log = LoggerFactory.getLogger(WalletSetupListener.class);
    private final WalletRepository walletRepository;

    public WalletSetupListener(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    @Async("taskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleUserRegisteredEvent(UserRegisteredEvent event) {
        log.info("Received UserRegisteredEvent for user id: {}", event.getUserId());
        
        // Check if wallet already exists
        if (walletRepository.findByUserId(event.getUserId()).isPresent()) {
            log.warn("Wallet already exists for user id: {}", event.getUserId());
            return;
        }

        Wallet newWallet = Wallet.create(
            TimeOrderedIdGenerator.nextId(),
                event.getUserId(),
                "VND"
        );
        
        walletRepository.save(newWallet);
        log.info("Created new wallet {} for user {}", newWallet.getId(), event.getUserId());
    }
}