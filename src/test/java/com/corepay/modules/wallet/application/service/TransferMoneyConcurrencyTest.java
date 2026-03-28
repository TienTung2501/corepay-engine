package com.corepay.modules.wallet.application.service;

import com.corepay.modules.account.domain.entity.User;
import com.corepay.modules.account.domain.port.UserRepository;
import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import com.corepay.modules.wallet.infrastructure.persistence.repository.SpringDataTransactionHistoryRepository;
import com.corepay.modules.wallet.infrastructure.persistence.repository.SpringDataWalletRepository;
import com.corepay.support.AbstractIntegrationTest;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class TransferMoneyConcurrencyTest extends AbstractIntegrationTest {

    @Autowired
    private TransferMoneyService transferMoneyService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SpringDataWalletRepository springDataWalletRepository;

    @Autowired
    private SpringDataTransactionHistoryRepository transactionHistoryRepository;

    @BeforeEach
    void setUp() {
        transactionHistoryRepository.deleteAll();
        springDataWalletRepository.deleteAll();

        User userA = User.create("user-A", "user_a", passwordEncoder.encode("secret"));
        userA.updatePinHash(passwordEncoder.encode("123456"));
        userRepository.save(userA);

        User userB = User.create("user-B", "user_b", passwordEncoder.encode("secret"));
        userRepository.save(userB);

        walletRepository.save(new Wallet("wallet-A", "user-A", new BigDecimal("10000000"), "VND", 0L));
        walletRepository.save(new Wallet("wallet-B", "user-B", BigDecimal.ZERO, "VND", 0L));
    }

    @Test
    void shouldTransferAccurately_when100ConcurrentRequestsRunAtSameTime() throws Exception {
        int threadCount = 100;
        BigDecimal amountPerTransfer = new BigDecimal("100000");

        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        List<Future<Void>> futures = new ArrayList<>(threadCount);

        try {
            for (int i = 0; i < threadCount; i++) {
                futures.add(executorService.submit(transferTask(startGate, amountPerTransfer)));
            }

            startGate.countDown();

            for (Future<Void> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            executorService.shutdown();
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        }

        Wallet walletA = walletRepository.findById("wallet-A").orElseThrow();
        Wallet walletB = walletRepository.findById("wallet-B").orElseThrow();

        assertThat(walletA.getBalance()).isEqualByComparingTo("0");
        assertThat(walletB.getBalance()).isEqualByComparingTo("10000000");

        Method lockMethod = SpringDataWalletRepository.class.getMethod("findByIdForUpdate", String.class);
        Lock lockAnnotation = lockMethod.getAnnotation(Lock.class);
        assertThat(lockAnnotation).isNotNull();
        assertThat(lockAnnotation.value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }

    private Callable<Void> transferTask(CountDownLatch startGate, BigDecimal amountPerTransfer) {
        return () -> {
            boolean started = startGate.await(10, TimeUnit.SECONDS);
            assertThat(started).isTrue();
            transferMoneyService.transfer("user-A", "wallet-A", "wallet-B", amountPerTransfer, "123456");
            return null;
        };
    }
}
