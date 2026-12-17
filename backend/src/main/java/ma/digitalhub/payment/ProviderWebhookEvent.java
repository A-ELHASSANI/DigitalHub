package ma.digitalhub.payment;

/**
 * Normalized webhook event AFTER signature verification. Duplicate events are
 * rejected by the (provider, providerEventId) unique index on webhook_events
 * — the same event can never be processed twice.
 */
public record ProviderWebhookEvent(
        String providerEventId,
        String type,
        String providerReference,
        WebhookPaymentStatus paymentStatus,
        String rawPayload
) {
    public enum WebhookPaymentStatus {
        PENDING, SUCCEEDED, FAILED, CANCELLED, REFUNDED, UNKNOWN
    }
}
