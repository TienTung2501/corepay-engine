package com.corepay.modules.payment.application.service;

import com.corepay.modules.payment.domain.entity.OutboxEvent;
import com.corepay.modules.payment.domain.entity.PaymentOrder;
import com.corepay.modules.payment.domain.port.OutboxRepository;
import com.corepay.modules.payment.domain.port.PaymentOrderRepository;
import com.corepay.modules.payment.infrastructure.client.ExternalBillingClient;
import com.corepay.modules.wallet.application.service.TransferMoneyService;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.cloud.contract.wiremock.AutoConfigureWireMock;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.getAllServeEvents;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.reset;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
		"spring.flyway.enabled=false",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.datasource.url=jdbc:h2:mem:wiremock-resilience;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.task.scheduling.enabled=false",
		"spring.kafka.listener.auto-startup=false",
		"app.payment.external-billing.url=http://localhost:${wiremock.server.port}",
		"app.payment.external-billing.max-retry-attempts=3",
		"app.payment.external-billing.initial-retry-delay-ms=10",
		"app.payment.external-billing.retry-backoff-multiplier=1.0",
		"app.payment.external-billing.max-retry-delay-ms=10",
		"resilience4j.circuitbreaker.instances.paymentService.sliding-window-type=COUNT_BASED",
		"resilience4j.circuitbreaker.instances.paymentService.sliding-window-size=5",
		"resilience4j.circuitbreaker.instances.paymentService.minimum-number-of-calls=5",
		"resilience4j.circuitbreaker.instances.paymentService.failure-rate-threshold=50",
		"resilience4j.circuitbreaker.instances.paymentService.wait-duration-in-open-state=60s",
		"resilience4j.circuitbreaker.instances.paymentService.permitted-number-of-calls-in-half-open-state=2"
})
@AutoConfigureWireMock(port = 0)
@ActiveProfiles("test")
class PaymentServiceWireMockTest {

	@Autowired
	private ExternalBillingClient externalBillingClient;

	@Autowired
	private AsyncBillingProcessor asyncBillingProcessor;

	@Autowired
	private CircuitBreakerRegistry circuitBreakerRegistry;

	@MockBean
	private PaymentOrderRepository paymentOrderRepository;

	@MockBean
	private OutboxRepository outboxRepository;

	@MockBean
	private WalletRepository walletRepository;

	@MockBean
	private TransferMoneyService transferMoneyService;

	@MockBean
	private KafkaTemplate<String, String> kafkaTemplate;

	@MockBean
	private StringRedisTemplate stringRedisTemplate;

	@BeforeEach
	void setUp() {
		reset();
		circuitBreakerRegistry.circuitBreaker("paymentService").reset();
	}

	@Test
	void tc41_shouldRetryAndSucceedOnThirdAttempt() {
		stubFor(post(urlPathEqualTo("/external-billing/pay"))
				.inScenario("retry-success")
				.whenScenarioStateIs(STARTED)
				.willSetStateTo("second-failure")
				.willReturn(aResponse().withStatus(500)));

		stubFor(post(urlPathEqualTo("/external-billing/pay"))
				.inScenario("retry-success")
				.whenScenarioStateIs("second-failure")
				.willSetStateTo("third-success")
				.willReturn(aResponse().withStatus(500)));

		stubFor(post(urlPathEqualTo("/external-billing/pay"))
				.inScenario("retry-success")
				.whenScenarioStateIs("third-success")
				.willReturn(aResponse().withStatus(200)));

		boolean success = externalBillingClient.payBill("EVN", "BILL-RETRY-001");

		assertThat(success).isTrue();
		verify(3, postRequestedFor(urlPathEqualTo("/external-billing/pay")));
	}

	@Test
	void tc42_shouldOpenCircuitBreakerWhenPartnerKeepsFailing() {
		stubFor(post(urlPathEqualTo("/external-billing/pay"))
				.willReturn(aResponse().withStatus(500)));

		for (int i = 0; i < 5; i++) {
			boolean result = externalBillingClient.payBill("EVN", "BILL-CB-" + i);
			assertThat(result).isFalse();
		}

		CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker("paymentService");
		assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

		int beforeCalls = getAllServeEvents().size();
		boolean fallbackResult = externalBillingClient.payBill("EVN", "BILL-CB-AFTER-OPEN");
		int afterCalls = getAllServeEvents().size();

		assertThat(fallbackResult).isFalse();
		assertThat(afterCalls).isEqualTo(beforeCalls);
	}

	@Test
	void tc43_shouldMarkFailedAndRefundWhenPartnerFailsPermanently() {
		String orderId = "order-fail-1";
		String walletId = "wallet-user-1";
		BigDecimal amount = new BigDecimal("200000");

		stubFor(post(urlPathEqualTo("/external-billing/pay"))
				.willReturn(aResponse().withStatus(500)));

		when(paymentOrderRepository.transitionStatus(orderId,
				PaymentOrder.PaymentStatus.PROCESSING,
				PaymentOrder.PaymentStatus.FAILED)).thenReturn(true);

		asyncBillingProcessor.processExternalBillingAsync(orderId, walletId, "EVN", "BILL-FAIL-001", amount);

		Awaitility.await()
				.atMost(5, TimeUnit.SECONDS)
				.untilAsserted(() -> {
					org.mockito.Mockito.verify(paymentOrderRepository).transitionStatus(
							orderId,
							PaymentOrder.PaymentStatus.PROCESSING,
							PaymentOrder.PaymentStatus.FAILED
					);
					org.mockito.Mockito.verify(transferMoneyService).systemTransfer(
							"SYSTEM_WALLET",
							walletId,
							amount,
							"REFUND-" + orderId
					);
				});

		org.mockito.Mockito.verify(outboxRepository, never()).save(any(OutboxEvent.class));
	}
}
