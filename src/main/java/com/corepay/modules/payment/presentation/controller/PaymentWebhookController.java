package com.corepay.modules.payment.presentation.controller;

import com.corepay.modules.payment.application.service.PaymentWebhookService;
import com.corepay.shared.security.WebhookSignatureVerifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/webhooks/payments")
public class PaymentWebhookController {

    private static final Logger log = LoggerFactory.getLogger(PaymentWebhookController.class);
    private final WebhookSignatureVerifier signatureVerifier;
    private final PaymentWebhookService paymentWebhookService;

    public PaymentWebhookController(WebhookSignatureVerifier signatureVerifier,
                                    PaymentWebhookService paymentWebhookService) {
        this.signatureVerifier = signatureVerifier;
        this.paymentWebhookService = paymentWebhookService;
    }

    @PostMapping("/callback")
    public ResponseEntity<String> handleGatewayCallback(
            @RequestHeader("X-Provider-Signature") String signature,
            @RequestBody String payload) {
        if (!signatureVerifier.verifySignature(payload, signature)) {
            throw new SecurityException("Invalid provider signature");
        }

        paymentWebhookService.handleGatewayCallback(payload);
        log.info("[WEBHOOK] Nhận được kết quả thanh toán từ External Gateway. Payload: {}", payload);
        return ResponseEntity.ok("ACKNOWLEDGED");
    }
}