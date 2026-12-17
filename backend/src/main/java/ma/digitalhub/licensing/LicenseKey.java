package ma.digitalhub.licensing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ma.digitalhub.catalog.Product;
import ma.digitalhub.shared.domain.BaseEntity;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * One sellable license key. The key value is stored as AES-256-GCM ciphertext
 * (AesGcmCipher); `key_hash` is a SHA-256 dedup fingerprint and can never
 * reveal the key. `order_item_id` is set on allocation — the DB partial unique
 * index on that column makes double allocation impossible (ADR-006).
 *
 * Owned by the licensing module; the catalog references this aggregate only
 * through LicenseInventoryService (module boundary rule, ARCHITECTURE.md §3).
 */
@Entity
@Table(name = "license_keys")
@Getter
@Setter
public class LicenseKey extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 600)
    private String ciphertext;

    @Column(name = "key_hash", nullable = false, length = 64)
    private String keyHash;

    @Column(name = "cipher_version", nullable = false)
    private short cipherVersion = 1;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private LicenseKeyStatus status = LicenseKeyStatus.AVAILABLE;

    /** Allocated order item (order module arrives in Increment 2). */
    @Column(name = "order_item_id")
    private UUID orderItemId;

    @Column(name = "allocated_at")
    private OffsetDateTime allocatedAt;

    @Column
    private String note;
}
