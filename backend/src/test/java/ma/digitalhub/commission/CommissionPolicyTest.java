package ma.digitalhub.commission;

import ma.digitalhub.catalog.Category;
import ma.digitalhub.catalog.Product;
import ma.digitalhub.shared.config.CommissionProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Commission math must be exact (ADR-003): BigDecimal, scale 2, HALF_UP.
 */
class CommissionPolicyTest {

    private CommissionPolicy policy;
    private Product product;

    @BeforeEach
    void setUp() {
        policy = new CommissionPolicy(new CommissionProperties(new BigDecimal("15.00")));
        Category category = new Category();
        category.setSlug("gaming");
        category.setCommissionRatePct(new BigDecimal("8.00"));
        product = new Product();
        product.setCategory(category);
    }

    @Test
    @DisplayName("gaming 8% on 249.50 MAD -> commission 19.96, seller 229.54")
    void gamingRateApplied() {
        CommissionQuote quote = policy.quote(product, new BigDecimal("249.50"));
        assertThat(quote.ratePercent()).isEqualByComparingTo("8.00");
        assertThat(quote.commissionAmount()).isEqualByComparingTo("19.96");
        assertThat(quote.sellerNetAmount()).isEqualByComparingTo("229.54");
        assertThat(quote.grossAmount()).isEqualByComparingTo("249.50");
    }

    @Test
    @DisplayName("commission + seller net always equals gross")
    void sumEqualsGross() {
        CommissionQuote quote = policy.quote(product, new BigDecimal("73.37"));
        assertThat(quote.commissionAmount().add(quote.sellerNetAmount()))
                .isEqualByComparingTo(quote.grossAmount());
    }

    @Test
    @DisplayName("half-up rounding: 99.99 at 15% (default fallback) -> 15.00 / 84.99")
    void halfUpRounding() {
        Category nullRateCategory = new Category();
        nullRateCategory.setCommissionRatePct(null);
        Product noRate = new Product();
        noRate.setCategory(nullRateCategory);
        CommissionQuote quote = policy.quote(noRate, new BigDecimal("99.99"));
        assertThat(quote.ratePercent()).isEqualByComparingTo("15.00");
        assertThat(quote.commissionAmount()).isEqualByComparingTo("15.00");
        assertThat(quote.sellerNetAmount()).isEqualByComparingTo("84.99");
    }

    @Test
    @DisplayName("e-books 15% on 100.00 -> 15.00 / 85.00")
    void ebooksRate() {
        Category ebooks = new Category();
        ebooks.setSlug("ebooks-templates");
        ebooks.setCommissionRatePct(new BigDecimal("15.00"));
        Product p = new Product();
        p.setCategory(ebooks);
        CommissionQuote quote = policy.quote(p, new BigDecimal("100.00"));
        assertThat(quote.commissionAmount()).isEqualByComparingTo("15.00");
        assertThat(quote.sellerNetAmount()).isEqualByComparingTo("85.00");
    }

    @Test
    @DisplayName("no category at all falls back to default rate")
    void noCategoryFallsBack() {
        Product noCategory = new Product();
        noCategory.setCategory(null);
        CommissionQuote quote = policy.quote(noCategory, new BigDecimal("200.00"));
        assertThat(quote.ratePercent()).isEqualByComparingTo("15.00");
        assertThat(quote.commissionAmount()).isEqualByComparingTo("30.00");
    }

    @Test
    @DisplayName("zero-price product produces zero commission and zero net")
    void zeroPrice() {
        CommissionQuote quote = policy.quote(product, BigDecimal.ZERO);
        assertThat(quote.commissionAmount()).isEqualByComparingTo("0.00");
        assertThat(quote.sellerNetAmount()).isEqualByComparingTo("0.00");
    }
}
