package ma.digitalhub.identity;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.identity.repo.RefreshTokenRepository;
import ma.digitalhub.shared.crypto.Hashes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.UUID;

/**
 * Opaque refresh tokens: 256-bit random values, SHA-256 hashed at rest.
 * Rotation: each refresh creates a new token and marks the old one revoked
 * (chained via replaced_by). Reuse of a revoked token revokes the whole
 * family for that user (ADR-005).
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;

    @Value("${app.jwt.refresh-token-ttl-days:30}")
    private int ttlDays;

    @Transactional
    public RefreshTokenIssue issue(User user) {
        byte[] raw = new byte[32];
        RANDOM.nextBytes(raw);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);

        RefreshToken entity = new RefreshToken();
        entity.setUser(user);
        entity.setTokenHash(Hashes.sha256Hex(rawToken));
        entity.setExpiresAt(OffsetDateTime.now(ZoneOffset.UTC).plus(ttlDays, ChronoUnit.DAYS));
        entity.setRevoked(false);
        RefreshToken saved = repository.save(entity);

        // opportunistic cleanup of expired tokens for this user
        repository.deleteByUserIdAndExpiresAtBefore(
                user.getId(), OffsetDateTime.now(ZoneOffset.UTC));
        return new RefreshTokenIssue(rawToken, saved);
    }

    @Transactional
    public RefreshTokenIssue rotate(User user, RefreshToken used) {
        RefreshTokenIssue next = issue(user);
        used.setRevoked(true);
        used.setReplacedBy(next.entity().getId());
        repository.save(used);
        return next;
    }

    /** Reuse detection: a revoked token presented again nukes the whole family. */
    @Transactional
    public void revokeAllForUser(UUID userId) {
        repository.findByUserIdAndRevokedFalse(userId).forEach(token -> {
            token.setRevoked(true);
            repository.save(token);
        });
    }

    public java.util.Optional<RefreshToken> findByRawToken(String rawToken) {
        return repository.findByTokenHash(Hashes.sha256Hex(rawToken));
    }

    public record RefreshTokenIssue(String raw, RefreshToken entity) {
    }
}
