package ma.digitalhub.payment;

/**
 * Result of a payment creation: a provider reference + where the buyer must
 * be redirected (hosted page or widget). NEVER implies payment success —
 * only a signed webhook or an explicit server-side verification can mark a
 * payment SUCCEEDED (project rule #14, ADR-008).
 */
public record ProviderPayment(
        String providerReference,
        String redirectUrl,
        ProviderPaymentStatus status
) {
    public enum ProviderPaymentStatus {
        CREATED, PENDING, FAILED
    }
}
