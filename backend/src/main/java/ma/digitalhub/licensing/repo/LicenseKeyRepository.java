package ma.digitalhub.licensing.repo;

import ma.digitalhub.licensing.LicenseKey;
import ma.digitalhub.licensing.LicenseKeyStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface LicenseKeyRepository extends JpaRepository<LicenseKey, UUID> {

    /**
     * Race-safe allocation pick: locks the oldest AVAILABLE row for this
     * product, skipping rows already locked by concurrent transactions
     * (ADR-006). The partial unique index on order_item_id is the final
     * backstop against double allocation.
     */
    @Query(value = """
            SELECT * FROM license_keys
            WHERE product_id = :productId AND status = 'AVAILABLE'
            ORDER BY created_at
            LIMIT 1
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<LicenseKey> lockFirstAvailable(@Param("productId") UUID productId);

    long countByProductIdAndStatus(UUID productId, LicenseKeyStatus status);

    boolean existsByProductIdAndKeyHash(UUID productId, String keyHash);

    boolean existsByOrderItemId(UUID orderItemId);
}
