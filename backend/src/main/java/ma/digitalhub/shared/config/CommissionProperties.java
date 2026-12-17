package ma.digitalhub.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "app.commission")
public record CommissionProperties(BigDecimal defaultRatePercent) {

    public CommissionProperties {
        defaultRatePercent = defaultRatePercent == null
                ? new BigDecimal("15.00")
                : defaultRatePercent;
    }
}
