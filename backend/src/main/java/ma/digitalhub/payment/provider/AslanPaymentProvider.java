package ma.digitalhub.payment.provider;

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

/**
 * Aslan (aslan.ma) — primary MVP candidate for MAD marketplace flows:
 * verified split payments, seller payouts, KYC/KYB onboarding
 * (docs/payment-research.md). Implementation is intentionally blocked until a
 * signed contract grants us API credentials — never ship guessed endpoints
 * or simulated success (project rule #13/#14).
 */
@Component
@Profile("prod")
public class AslanPaymentProvider implements PaymentProvider {

    @Override
    public PaymentProviderId id() {
        return PaymentProviderId.ASLAN;
    }

    @Override
    public ProviderPayment createPayment(PaymentInitiation initiation) {
        throw new IllegalStateException(
                "Aslan integration pending signed contract + sandbox credentials. " +
                "See docs/payment-research.md — until then use the TEST provider in non-prod.");
    }

    @Override
    public ProviderWebhookEvent parseWebhook(String rawPayload, Map<String, String> headers) {
        throw new IllegalStateException("Aslan integration pending signed contract.");
    }

    @Override
    public boolean supportsRefunds() {
        return false;
    }

    @Override
    public Optional<String> refund(String providerReference, BigDecimal amount, String reason) {
        return Optional.empty();
    }
}
