package ma.digitalhub.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
        String corsAllowedOrigins,
        int loginRateLimitPerWindow,
        int loginRateWindowSeconds,
        int registerRateLimitPerWindow,
        int registerRateWindowSeconds,
        int lockoutThreshold,
        int lockoutMinutes
) {
}
