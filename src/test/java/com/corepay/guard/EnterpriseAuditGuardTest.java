package com.corepay.guard;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnterpriseAuditGuardTest {

    @Test
    void outboxProcessorMustUseBoundedBatch() throws Exception {
        String source = read("src/main/java/com/corepay/modules/payment/infrastructure/scheduler/OutboxEventProcessor.java");
        assertTrue(source.contains("OUTBOX_BATCH_SIZE"), "Outbox processor must define explicit batch size");
        assertTrue(source.contains("findPendingEvents(OUTBOX_BATCH_SIZE)"), "Outbox processor must fetch pending events by bounded batch");
    }

    @Test
    void websocketMustNotUseWildcardOrigins() throws Exception {
        String source = read("src/main/java/com/corepay/shared/websocket/WebSocketConfig.java");
        assertFalse(source.contains("setAllowedOriginPatterns(\"*\")"), "Wildcard websocket origins are forbidden");
    }

    @Test
    void webhookCallbackMustVerifyProviderSignature() throws Exception {
        String source = read("src/main/java/com/corepay/modules/payment/presentation/controller/PaymentWebhookController.java");
        assertTrue(source.contains("signatureVerifier.verifySignature"), "Webhook callback must verify HMAC signature");
    }

    @Test
    void securityConfigMustGuardActuatorByPolicy() throws Exception {
        String source = read("src/main/java/com/corepay/shared/security/SecurityConfig.java");
        assertTrue(source.contains("expose-actuator"), "Actuator exposure must be controlled by config");
        assertFalse(source.contains("requestMatchers(\"/actuator/**\").permitAll()"), "Actuator must not be permitAll unconditionally");
    }

    @Test
    void defaultsMustBeHardenedInApplicationConfig() throws Exception {
        String source = read("src/main/resources/application.yml");
        assertTrue(source.contains("expose-actuator: false"), "Default actuator exposure must be disabled");
        assertTrue(source.contains("allowed-origins"), "Websocket origin allowlist must be configured");
        assertTrue(source.contains("hmac-secret"), "Webhook HMAC secret must be configured");
        assertFalse(source.contains("spring.json.trusted.packages: \"*\""), "Kafka trusted packages wildcard is forbidden");
    }

    @Test
    void jwtProviderMustNotUseDefaultSecretFallback() throws Exception {
        String source = read("src/main/java/com/corepay/shared/security/JwtTokenProvider.java");
        assertFalse(source.contains("app.jwt.secret:"), "JWT secret must not have a code-level fallback value");
    }

    @Test
    void refreshTokenMustBeRotatedOnRefresh() throws Exception {
        String source = read("src/main/java/com/corepay/modules/account/application/service/AuthService.java");
        assertTrue(source.contains("refreshTokenRepository.deleteByToken(refreshTokenStr)"), "Refresh flow must revoke old token");
        assertTrue(source.contains("createAndSaveRefreshToken(user.getId())"), "Refresh flow must mint a new refresh token");
    }

    @Test
    void depositEndpointMustUseExplicitIdempotencyRequestId() throws Exception {
        String depositRequest = read("src/main/java/com/corepay/modules/wallet/application/dto/request/DepositRequest.java");
        String walletController = read("src/main/java/com/corepay/modules/wallet/presentation/controller/WalletController.java");

        assertTrue(depositRequest.contains("requestId"), "Deposit request DTO must include requestId field");
        assertTrue(walletController.contains("@com.corepay.shared.annotation.Idempotent(keyArg = \"requestId\""),
                "Deposit endpoint must enforce idempotency by requestId");
    }

    @Test
    void securityConfigMustNotDisableCors() throws Exception {
        String source = read("src/main/java/com/corepay/shared/security/SecurityConfig.java");
        assertFalse(source.contains(".cors(AbstractHttpConfigurer::disable)"), "CORS must not be globally disabled");
        assertTrue(source.contains("corsConfigurationSource"), "CORS should be driven by explicit configuration");
    }

    private String read(String relativePath) throws Exception {
        Path path = Path.of(relativePath);
        assertTrue(Files.exists(path), "Required file not found: " + relativePath);
        return Files.readString(path);
    }
}
