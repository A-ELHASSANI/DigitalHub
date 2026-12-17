package ma.digitalhub.commission;

import java.math.BigDecimal;

/**
 * Commission quote for one order line: each seller's revenue and the platform
 * commission are computed independently (multi-seller order requirement).
 */
public record CommissionQuote(
        BigDecimal grossAmount,
        BigDecimal ratePercent,
        BigDecimal commissionAmount,
        BigDecimal sellerNetAmount
) {
}
