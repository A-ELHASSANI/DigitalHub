package ma.digitalhub.payment.provider;

import lombok.extern.slf4j.Slf4j;
import ma.digitalhub.payment.PaymentInitiation;
import ma.digitalhub.payment.PaymentProvider;
import ma.digitalhub.payment.PaymentProviderId;
import ma.digitalhub.payment.ProviderPayment;
import ma.digitalhub.payment.ProviderWebhookEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * DEV/TEST ONLY provider (profiles dev/docker/test).
 *
 * Hard rules it obeys (ADR-008, project rule #14):
 *  - createPayment ALWAYS returns PENDING, never SUCCEEDED — payment success
 *    can only be simulated through a signed webhook exchange, exactly like
 *    production;
 *  - the webhook HMAC flow mirrors the real contract so the Increment 2
 *    pipeline (signature check → event dedup → order transition) is fully
 *    testable offline.
 */
@Slf4j
@Component
@Profile({"dev", "docker", "test"})
public class TestPaymentProvider implements PaymentProvider {

    public static final String SIGNATURE_HEADER = "X-Test-Signature";

    @Override
    public PaymentProviderId id() {
        return PaymentProviderId.TEST;
    }

    @Override
    public ProviderPayment createPayment(PaymentInitiation initiation) {
        log.info("TEST provider: payment created for order {} ({} {}) — stays PENDING until a signed webhook arrives",
                initiation.orderNumber(), initiation.amount(), initiation.currency());
        return new ProviderPayment(
                "test_" + UUID.randomUUID(),
                "/checkout/test-gateway?ref=" + initiation.idempotencyKey(),
                ProviderPayment.ProviderPaymentStatus.PENDING);
    }

    @Override
    public ProviderWebhookEvent parseWebhook(String rawPayload, Map<String, String> headers) {
        // In test mode the "signature" is the payload hash echoed by the caller
        // (see docs) — production providers use real HMAC (Aslan/Stripe/Paddle).
        String signature = headers.getOrDefault(SIGNATURE_HEADER, headers.getOrDefault("x-test-signature", ""));
        if (signature == null || signature.isBlank()) {
            throw new IllegalArgumentException("Missing webhook signature header");
        }
        String expected = ma.digitalhub.shared.crypto.Hashes.sha256Hex(rawPayload).substring(0, 32);
        if (!expected.equals(signature)) {
            throw new IllegalArgumentException("Invalid webhook signature");
        }
        String providerEventId = headers.getOrDefault("X-Test-Event-Id", "evt_" + UUID.randomUUID());
        return new ProviderWebhookEvent(
                providerEventId,
                "test.payment.succeeded",
                extractReference(rawPayload),
                ProviderWebhookEvent.WebhookPaymentStatus.SUCCEEDED,
                rawPayload);
    }

    @Override
    public boolean supportsRefunds() {
        return false;
    }

    @Override
    public Optional<String> refund(String providerReference, BigDecimal amount, String reason) {
        return Optional.empty();
    }

    private String extractReference(String rawPayload) {
        // minimal, stable extraction for the test contract: {"ref":"test_..."}
        int idx = rawPayload == null ? -1 : rawPayload.indexOf("\"ref\":\"");
        if (idx < 0) {
            return "unknown";
        }
        int start = idx + 7;
        int end = rawPayload.indexOf('"', start);
        return end > start ? rawPayload.substring(start, end) : "unknown";
    }
}
