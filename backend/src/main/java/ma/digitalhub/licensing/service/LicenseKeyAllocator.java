package ma.digitalhub.licensing.service;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.licensing.LicenseKey;
import ma.digitalhub.licensing.repo.LicenseKeyRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Allocates one license key to an order item inside a single transaction.
 *
 * Concurrency guarantees (ADR-006):
 *  1. SELECT ... FOR UPDATE SKIP LOCKED — two parallel checkouts never pick
 *     the same row and never block each other;
 *  2. partial UNIQUE index on license_keys(order_item_id) — even a bug or a
 *     race cannot allocate the same order item twice;
 *  3. exhausted stock raises LicenseAllocationExhausted.
 */
@Service
@RequiredArgsConstructor
public class LicenseKeyAllocator {

    private final LicenseKeyRepository licenseKeys;

    @Transactional
    public LicenseKey allocate(UUID productId, UUID orderItemId) {
        LicenseKey candidate = licenseKeys.lockFirstAvailable(productId)
                .orElseThrow(() -> new LicenseAllocationExhausted(productId));
        try {
            candidate.setOrderItemId(orderItemId);
            candidate.setAllocatedAt(OffsetDateTime.now(ZoneOffset.UTC));
            candidate.setStatus(ma.digitalhub.licensing.LicenseKeyStatus.RESERVED);
            return licenseKeys.save(candidate);
        } catch (DataIntegrityViolationException e) {
            // order_item_id unique violation — already allocated
            throw new LicenseAlreadyAllocatedException(orderItemId);
        }
    }

    public static class LicenseAllocationExhausted extends RuntimeException {
        public LicenseAllocationExhausted(UUID productId) {
            super("No license key in stock for product " + productId);
        }
    }

    public static class LicenseAlreadyAllocatedException extends RuntimeException {
        public LicenseAlreadyAllocatedException(UUID orderItemId) {
            super("Order item " + orderItemId + " already holds a license key");
        }
    }
}
