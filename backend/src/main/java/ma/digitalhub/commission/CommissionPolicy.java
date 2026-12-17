package ma.digitalhub.commission;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.Category;
import ma.digitalhub.catalog.Product;
import ma.digitalhub.shared.config.CommissionProperties;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Commission engine (ADR-003/010):
 *  - rate comes from the product category (configurable in DB) and falls back
 *    to the platform default;
 *  - money math is BigDecimal, scale 2, HALF_UP;
 *  - the same quote is snapshotted onto order_items at checkout time so
 *    later rate changes never rewrite past orders.
 */
@Service
@RequiredArgsConstructor
public class CommissionPolicy {

    private final CommissionProperties properties;

    public CommissionQuote quote(Product product, BigDecimal grossAmount) {
        Category category = product.getCategory();
        BigDecimal rate = category != null && category.getCommissionRatePct() != null
                ? category.getCommissionRatePct()
                : properties.defaultRatePercent();

        BigDecimal normalizedGross = grossAmount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal commission = normalizedGross
                .multiply(rate)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal sellerNet = normalizedGross.subtract(commission);
        return new CommissionQuote(normalizedGross, rate, commission, sellerNet);
    }

    /** Default rate accessor (for admin display / tests). */
    public BigDecimal defaultRatePercent() {
        return properties.defaultRatePercent();
    }
}
