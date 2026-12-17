package ma.digitalhub.licensing.service;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.DeliveryType;
import ma.digitalhub.catalog.Product;
import ma.digitalhub.licensing.LicenseKey;
import ma.digitalhub.licensing.LicenseKeyStatus;
import ma.digitalhub.licensing.repo.LicenseKeyRepository;
import ma.digitalhub.shared.crypto.AesGcmCipher;
import ma.digitalhub.shared.crypto.Hashes;
import ma.digitalhub.shared.error.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Encrypted license inventory (ADR-006): keys are encrypted at rest
 * (AES-256-GCM), deduplicated per product via SHA-256 hash, never returned
 * in listings — only allocated to a paid order item (delivery, Increment 2).
 */
@Service
@RequiredArgsConstructor
public class LicenseInventoryService {

    private final LicenseKeyRepository licenseKeys;
    private final AesGcmCipher cipher;

    @Transactional
    public LicenseKeyImportResult importKeys(Product product, java.util.List<String> keys) {
        if (product.getDeliveryType() != DeliveryType.LICENSE_KEY) {
            throw new BusinessException(HttpStatus.CONFLICT, "WRONG_DELIVERY_TYPE",
                    "This product is delivered as a file, not license keys");
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String key : keys) {
            if (key != null && !key.isBlank()) {
                unique.add(key.trim());
            }
        }
        if (unique.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "NO_KEYS", "No usable keys in the request");
        }

        int imported = 0;
        int duplicates = 0;
        for (String key : unique) {
            String hash = Hashes.sha256Hex(product.getId() + ":" + key);
            if (licenseKeys.existsByProductIdAndKeyHash(product.getId(), hash)) {
                duplicates++;
                continue;
            }
            LicenseKey entity = new LicenseKey();
            entity.setProduct(product);
            entity.setKeyHash(hash);
            entity.setCiphertext(cipher.encrypt(key));
            entity.setCipherVersion((short) 1);
            entity.setStatus(LicenseKeyStatus.AVAILABLE);
            licenseKeys.save(entity);
            imported++;
        }
        return new LicenseKeyImportResult(imported, duplicates);
    }

    public long countAvailable(UUID productId) {
        return licenseKeys.countByProductIdAndStatus(productId, LicenseKeyStatus.AVAILABLE);
    }

    public LicenseInventoryDto inventoryOf(UUID productId) {
        return new LicenseInventoryDto(
                licenseKeys.countByProductIdAndStatus(productId, LicenseKeyStatus.AVAILABLE),
                licenseKeys.countByProductIdAndStatus(productId, LicenseKeyStatus.RESERVED),
                licenseKeys.countByProductIdAndStatus(productId, LicenseKeyStatus.SOLD),
                licenseKeys.countByProductIdAndStatus(productId, LicenseKeyStatus.DISABLED));
    }

    public record LicenseKeyImportResult(int imported, int duplicates) {
    }

    public record LicenseInventoryDto(long available, long reserved, long sold, long disabled) {
    }
}
