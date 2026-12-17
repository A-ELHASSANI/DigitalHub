package ma.digitalhub.payment;

import java.math.BigDecimal;

/**
 * Payment initiation request created by the checkout service (Increment 2).
 * The SPI is provider-independent: no provider SDK types cross this boundary.
 */
public record PaymentInitiation(
        String orderId,
        String orderNumber,
        BigDecimal amount,
        String currency,
        String idempotencyKey,
        String successReturnUrl,
        String cancelReturnUrl
) {
}
