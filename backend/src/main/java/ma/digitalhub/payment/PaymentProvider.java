package ma.digitalhub.payment;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

/**
 * Provider-independent payment SPI (ADR-008). Implementations are Spring
 * beans registered in PaymentProviderRegistry; the checkout module depends
 * ONLY on this interface, never on a provider SDK.
 *
 * Verified provider facts: docs/payment-research.md.
 */
public interface PaymentProvider {

    PaymentProviderId id();

    /** Create a payment on the provider side. Never marks success. */
    ProviderPayment createPayment(PaymentInitiation initiation);

    /**
     * Verify the webhook signature AND map it to a normalized event.
     * Must throw on invalid signature — no verification, no processing.
     */
    ProviderWebhookEvent parseWebhook(String rawPayload, Map<String, String> headers);

    boolean supportsRefunds();

    default Optional<String> refund(String providerReference, BigDecimal amount, String reason) {
        return Optional.empty();
    }
}
