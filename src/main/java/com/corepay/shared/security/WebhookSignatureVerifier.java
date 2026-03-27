package com.corepay.shared.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class WebhookSignatureVerifier {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private final String secret;

    public WebhookSignatureVerifier(@Value("${app.webhook.hmac-secret:dev-webhook-secret}") String secret) {
        this.secret = secret;
    }

    public boolean verifySignature(String payload, String providedSignature) {
        if (payload == null || providedSignature == null || providedSignature.isBlank()) {
            return false;
        }

        String normalizedProvided = normalize(providedSignature);
        String expected = computeHexHmac(payload);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                normalizedProvided.getBytes(StandardCharsets.UTF_8)
        );
    }

    private String normalize(String signature) {
        String trimmed = signature.trim();
        String prefix = "sha256=";
        if (trimmed.regionMatches(true, 0, prefix, 0, prefix.length())) {
            return trimmed.substring(prefix.length()).toLowerCase();
        }
        return trimmed.toLowerCase();
    }

    private String computeHexHmac(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return toHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to verify webhook signature", ex);
        }
    }

    private String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
