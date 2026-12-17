package ma.digitalhub.identity.repo;

import ma.digitalhub.identity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findByUserIdAndRevokedFalse(UUID userId);

    long deleteByUserIdAndExpiresAtBefore(UUID userId, java.time.OffsetDateTime threshold);
}
