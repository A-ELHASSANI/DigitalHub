package ma.digitalhub.shared.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import ma.digitalhub.shared.config.JwtProperties;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Creates and verifies HS256 access tokens. Refresh tokens are opaque random
 * values hashed with SHA-256 at rest (see identity module) — only access
 * tokens are JWTs (ADR-005).
 */
@Slf4j
@Service
public class JwtService {

    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_ROLES = "roles";

    private final SecretKey key;
    private final JwtProperties props;

    public JwtService(JwtProperties props) {
        this.props = props;
        this.key = Keys.hmacShaKeyFor(props.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(AppPrincipal principal) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(props.issuer())
                .subject(principal.userId().toString())
                .claim(CLAIM_EMAIL, principal.email())
                .claim(CLAIM_ROLES, principal.roles())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(props.accessTokenTtlMinutes(), ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    /**
     * @return the principal, or null if the token is missing/invalid/expired.
     */
    @SuppressWarnings("unchecked")
    public AppPrincipal parseAccessToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(props.issuer())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            UUID userId = UUID.fromString(claims.getSubject());
            String email = claims.get(CLAIM_EMAIL, String.class);
            Set<String> roles = new LinkedHashSet<>();
            Object rawRoles = claims.get(CLAIM_ROLES);
            if (rawRoles instanceof List<?> list) {
                list.forEach(r -> roles.add(String.valueOf(r)));
            } else if (rawRoles instanceof Set<?> set) {
                set.forEach(r -> roles.add(String.valueOf(r)));
            }
            return new AppPrincipal(userId, email, Set.copyOf(roles));
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Rejected access token: {}", e.getMessage());
            return null;
        }
    }

    public int accessTokenTtlMinutes() {
        return props.accessTokenTtlMinutes();
    }
}
