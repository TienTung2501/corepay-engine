package com.corepay.modules.payment.presentation.controller;

import com.corepay.modules.payment.application.dto.request.PayBillRequest;
import com.corepay.modules.payment.application.service.PaymentService;
import com.corepay.modules.wallet.infrastructure.persistence.entity.WalletJpaEntity;
import com.corepay.modules.wallet.infrastructure.persistence.repository.SpringDataTransactionHistoryRepository;
import com.corepay.modules.wallet.infrastructure.persistence.repository.SpringDataWalletRepository;
import com.corepay.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@AutoConfigureMockMvc
class IdempotencyIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SpringDataWalletRepository walletRepository;

    @Autowired
    private SpringDataTransactionHistoryRepository transactionHistoryRepository;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @SpyBean
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        transactionHistoryRepository.deleteAll();
        walletRepository.deleteAll();
        flushRedis();

        walletRepository.save(wallet("wallet-user-1", "user-1", "500000", "VND"));
        walletRepository.save(wallet("SYSTEM_WALLET", "system", "0", "VND"));
    }

    @Test
    void shouldAllowOnlyOneSuccess_when10ParallelRequestsUseSameBillCode() throws Exception {
        AtomicBoolean firstInvocation = new AtomicBoolean(true);
        doAnswer(invocation -> {
            if (firstInvocation.compareAndSet(true, false)) {
                Thread.sleep(400);
            }
            return invocation.callRealMethod();
        }).when(paymentService).payBill(anyString(), anyString(), anyString(), anyString(), any(BigDecimal.class));

        PayBillRequest request = new PayBillRequest();
        request.setWalletId("wallet-user-1");
        request.setProvider("EVN");
        request.setBillCode("BILL-IDEMPOTENT-001");
        request.setAmount(new BigDecimal("100000"));

        String jsonPayload = objectMapper.writeValueAsString(request);
        int totalRequests = 10;

        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService executorService = Executors.newFixedThreadPool(totalRequests);
        List<Future<Integer>> futures = new ArrayList<>(totalRequests);

        try {
            for (int i = 0; i < totalRequests; i++) {
                futures.add(executorService.submit(sendPaymentRequest(startGate, jsonPayload)));
            }

            startGate.countDown();

            int successCount = 0;
            int duplicateCount = 0;
            int unexpectedCount = 0;

            for (Future<Integer> future : futures) {
                int status = future.get(30, TimeUnit.SECONDS);
                if (status == 200) {
                    successCount++;
                } else if (status == 429) {
                    duplicateCount++;
                } else {
                    unexpectedCount++;
                }
            }

            assertThat(successCount).isGreaterThanOrEqualTo(1);
            assertThat(successCount + duplicateCount).isEqualTo(totalRequests);
            assertThat(unexpectedCount).isZero();
        } finally {
            executorService.shutdown();
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        }

        verify(paymentService, times(1))
                .payBill(anyString(), anyString(), anyString(), anyString(), any(BigDecimal.class));

        WalletJpaEntity userWallet = walletRepository.findById("wallet-user-1").orElseThrow();
        WalletJpaEntity systemWallet = walletRepository.findById("SYSTEM_WALLET").orElseThrow();

        assertThat(userWallet.getBalance()).isEqualByComparingTo("400000");
        assertThat(systemWallet.getBalance()).isEqualByComparingTo("100000");
    }

    private Callable<Integer> sendPaymentRequest(CountDownLatch startGate, String jsonPayload) {
        return () -> {
            boolean started = startGate.await(10, TimeUnit.SECONDS);
            assertThat(started).isTrue();
            return mockMvc.perform(post("/api/v1/payments/pay-bill")
                            .with(user("user-1").roles("USER"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonPayload))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        };
    }

    private WalletJpaEntity wallet(String id, String userId, String balance, String currency) {
        WalletJpaEntity wallet = new WalletJpaEntity();
        wallet.setId(id);
        wallet.setUserId(userId);
        wallet.setBalance(new BigDecimal(balance));
        wallet.setCurrency(currency);
        wallet.setVersion(0L);
        wallet.setCreatedAt(Instant.now());
        wallet.setUpdatedAt(Instant.now());
        return wallet;
    }

    private void flushRedis() {
        var connectionFactory = stringRedisTemplate.getConnectionFactory();
        if (connectionFactory == null) {
            return;
        }
        try (var connection = connectionFactory.getConnection()) {
            connection.serverCommands().flushDb();
        }
    }
}
