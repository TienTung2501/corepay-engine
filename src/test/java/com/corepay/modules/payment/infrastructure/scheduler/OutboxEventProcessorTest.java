package com.corepay.modules.payment.infrastructure.scheduler;

import com.corepay.modules.payment.domain.entity.OutboxEvent;
import com.corepay.modules.payment.domain.port.OutboxRepository;
import com.corepay.modules.payment.infrastructure.persistence.adapter.OutboxPersistenceAdapter;
import com.corepay.modules.payment.infrastructure.persistence.entity.OutboxJpaEntity;
import com.corepay.modules.payment.infrastructure.persistence.repository.SpringDataOutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import net.javacrumbs.shedlock.core.LockProvider;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DataJpaTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
		"logging.config=classpath:logback-test.xml",
		"spring.datasource.url=jdbc:h2:mem:outbox-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.flyway.enabled=false",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.task.scheduling.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({OutboxPersistenceAdapter.class, OutboxEventProcessorTest.OutboxEventProcessorTestConfig.class})
class OutboxEventProcessorTest {

	@MockBean
	private KafkaTemplate<String, String> kafkaTemplate;

	@Autowired
	private OutboxEventProcessor outboxEventProcessor;

	@Autowired
	private OutboxRepository outboxRepository;

	@Autowired
	private SpringDataOutboxRepository springDataOutboxRepository;

	@BeforeEach
	void setUp() {
		springDataOutboxRepository.deleteAll();
	}

	@Test
	void shouldPublishEventsAndMarkAsPublished() {
		// Arrange
		OutboxEvent firstEvent = new OutboxEvent("outbox-1", "PAYMENT_ORDER", "order-1", "PaymentCompletedEvent", "{\"paymentId\":\"order-1\"}");
		OutboxEvent secondEvent = new OutboxEvent("outbox-2", "PAYMENT_ORDER", "order-2", "PaymentCompletedEvent", "{\"paymentId\":\"order-2\"}");
		outboxRepository.save(firstEvent);
		outboxRepository.save(secondEvent);

		CompletableFuture<SendResult<String, String>> successFuture = CompletableFuture.completedFuture(null);
		when(kafkaTemplate.send(eq("payment-events"), anyString(), anyString())).thenReturn(successFuture);

		// Act
		outboxEventProcessor.processOutboxEvents();

		// Assert
		verify(kafkaTemplate, times(2)).send(eq("payment-events"), anyString(), anyString());

		OutboxJpaEntity firstStored = springDataOutboxRepository.findById("outbox-1").orElseThrow();
		OutboxJpaEntity secondStored = springDataOutboxRepository.findById("outbox-2").orElseThrow();
		assertThat(firstStored.getStatus()).isEqualTo(OutboxEvent.OutboxStatus.PUBLISHED.name());
		assertThat(secondStored.getStatus()).isEqualTo(OutboxEvent.OutboxStatus.PUBLISHED.name());
	}

	@Test
	void shouldNotMarkAsPublished_whenKafkaSendFails() {
		// Arrange
		OutboxEvent event = new OutboxEvent("outbox-3", "PAYMENT_ORDER", "order-3", "PaymentCompletedEvent", "{\"paymentId\":\"order-3\"}");
		outboxRepository.save(event);

		CompletableFuture<SendResult<String, String>> failedFuture = new CompletableFuture<>();
		failedFuture.completeExceptionally(new RuntimeException("Kafka unavailable"));
		when(kafkaTemplate.send(eq("payment-events"), anyString(), anyString())).thenReturn(failedFuture);

		// Act
		outboxEventProcessor.processOutboxEvents();

		// Assert
		OutboxJpaEntity storedEvent = springDataOutboxRepository.findById("outbox-3").orElseThrow();
		assertThat(storedEvent.getStatus()).isEqualTo(OutboxEvent.OutboxStatus.PENDING.name());
	}

	@TestConfiguration
	static class OutboxEventProcessorTestConfig {
		@Bean
		LockProvider lockProvider() {
			return lockConfiguration -> Optional.of(() -> {
			});
		}

		@Bean
		OutboxEventProcessor outboxEventProcessor(OutboxRepository outboxRepository,
												  KafkaTemplate<String, String> kafkaTemplate) {
			return new OutboxEventProcessor(outboxRepository, kafkaTemplate, 5000);
		}
	}
}

