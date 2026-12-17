package ma.digitalhub.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT configuration. Secret is mandatory (min 32 bytes) — the app refuses to
 * start with a missing/short secret rather than defaulting insecurely.
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        int accessTokenTtlMinutes,
        int refreshTokenTtlDays,
        String issuer
) {
    public JwtProperties {
        if (secret == null || secret.isBlank() || secret.getBytes().length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET is missing or shorter than 32 bytes — refusing to start. " +
                    "Generate one with: openssl rand -base64 32");
        }
    }
}
