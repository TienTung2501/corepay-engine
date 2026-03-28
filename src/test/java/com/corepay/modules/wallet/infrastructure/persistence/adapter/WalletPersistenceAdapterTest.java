package com.corepay.modules.wallet.infrastructure.persistence.adapter;

import com.corepay.modules.wallet.infrastructure.mapper.WalletMapperImpl;
import com.corepay.modules.wallet.infrastructure.persistence.entity.WalletJpaEntity;
import com.corepay.modules.wallet.infrastructure.persistence.repository.SpringDataWalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "logging.config=classpath:logback-test.xml",
    "spring.datasource.url=jdbc:h2:mem:wallet-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.flyway.enabled=false",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({WalletPersistenceAdapter.class, WalletMapperImpl.class})
class WalletPersistenceAdapterTest {

    @Autowired
    private WalletPersistenceAdapter walletPersistenceAdapter;

    @Autowired
    private SpringDataWalletRepository walletRepository;

    @BeforeEach
    void setUp() {
        walletRepository.deleteAll();
    }

    @Test
    void shouldDebitSuccessfully_whenBalanceIsSufficient() {
        // Arrange
        String walletId = "wallet-1";
        saveWallet(walletId, "user-1", "500000", "VND");

        // Act
        boolean debited = walletPersistenceAdapter.debitIfSufficient(walletId, new BigDecimal("200000"));

        // Assert
        assertThat(debited).isTrue();
        WalletJpaEntity updatedWallet = walletRepository.findById(walletId).orElseThrow();
        assertThat(updatedWallet.getBalance()).isEqualByComparingTo("300000");
    }

    @Test
    void shouldFailToDebit_whenBalanceIsInsufficient() {
        // Arrange
        String walletId = "wallet-2";
        saveWallet(walletId, "user-2", "100000", "VND");

        // Act
        boolean debited = walletPersistenceAdapter.debitIfSufficient(walletId, new BigDecimal("500000"));

        // Assert
        assertThat(debited).isFalse();
        WalletJpaEntity unchangedWallet = walletRepository.findById(walletId).orElseThrow();
        assertThat(unchangedWallet.getBalance()).isEqualByComparingTo("100000");
    }

    @Test
    void shouldCreditSuccessfully() {
        // Arrange
        String walletId = "wallet-3";
        saveWallet(walletId, "user-3", "100000", "VND");

        // Act
        boolean credited = walletPersistenceAdapter.credit(walletId, new BigDecimal("50000"));

        // Assert
        assertThat(credited).isTrue();
        WalletJpaEntity updatedWallet = walletRepository.findById(walletId).orElseThrow();
        assertThat(updatedWallet.getBalance()).isEqualByComparingTo("150000");
    }

    private void saveWallet(String id, String userId, String balance, String currency) {
        WalletJpaEntity wallet = new WalletJpaEntity();
        wallet.setId(id);
        wallet.setUserId(userId);
        wallet.setBalance(new BigDecimal(balance));
        wallet.setCurrency(currency);
        wallet.setVersion(0L);
        wallet.setCreatedAt(Instant.now());
        wallet.setUpdatedAt(Instant.now());
        walletRepository.save(wallet);
    }
}
