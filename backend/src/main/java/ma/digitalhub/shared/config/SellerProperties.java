package ma.digitalhub.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@ConfigurationProperties(prefix = "app.seller")
public record SellerProperties(Map<String, Integer> maxProducts) {

    /**
     * Product cap for a subscription plan (STARTER/PRO/BUSINESS). Defaults to a
     * permissive value if the plan is unknown, never blocks a seller silently.
     */
    public int productLimitFor(String plan) {
        if (plan == null || maxProducts == null) {
            return Integer.MAX_VALUE;
        }
        return maxProducts.getOrDefault(plan.toUpperCase(), Integer.MAX_VALUE);
    }
}
