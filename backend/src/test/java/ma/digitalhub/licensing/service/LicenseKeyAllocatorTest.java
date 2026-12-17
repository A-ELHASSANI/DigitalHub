package ma.digitalhub.licensing.service;

import ma.digitalhub.licensing.LicenseKey;
import ma.digitalhub.licensing.LicenseKeyStatus;
import ma.digitalhub.licensing.repo.LicenseKeyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Allocation invariants (ADR-006): lock pick, status transition, exhausted
 * stock, and the unique-index backstop translated into a domain exception.
 */
@ExtendWith(MockitoExtension.class)
class LicenseKeyAllocatorTest {

    @Mock
    private LicenseKeyRepository licenseKeys;

    private LicenseKeyAllocator allocator;

    private final UUID productId = UUID.randomUUID();
    private final UUID orderItemId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        allocator = new LicenseKeyAllocator(licenseKeys);
    }

    @Test
    @DisplayName("happy path: picked key becomes RESERVED for the order item")
    void allocatesLockedKey() {
        LicenseKey key = new LicenseKey();
        when(licenseKeys.lockFirstAvailable(productId)).thenReturn(Optional.of(key));
        when(licenseKeys.save(any(LicenseKey.class))).thenAnswer(inv -> inv.getArgument(0));

        LicenseKey allocated = allocator.allocate(productId, orderItemId);

        assertThat(allocated.getStatus()).isEqualTo(LicenseKeyStatus.RESERVED);
        assertThat(allocated.getOrderItemId()).isEqualTo(orderItemId);
        assertThat(allocated.getAllocatedAt()).isNotNull();
        verify(licenseKeys).lockFirstAvailable(productId);
    }

    @Test
    @DisplayName("empty stock raises LicenseAllocationExhausted")
    void exhaustedStockThrows() {
        when(licenseKeys.lockFirstAvailable(productId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> allocator.allocate(productId, orderItemId))
                .isInstanceOf(LicenseKeyAllocator.LicenseAllocationExhausted.class)
                .hasMessageContaining("No license key in stock");
    }

    @Test
    @DisplayName("unique-index violation (double allocation) becomes LicenseAlreadyAllocatedException")
    void doubleAllocationThrows() {
        LicenseKey key = new LicenseKey();
        when(licenseKeys.lockFirstAvailable(productId)).thenReturn(Optional.of(key));
        when(licenseKeys.save(any(LicenseKey.class)))
                .thenThrow(new DataIntegrityViolationException("license_keys_order_item_uk"));

        assertThatThrownBy(() -> allocator.allocate(productId, orderItemId))
                .isInstanceOf(LicenseKeyAllocator.LicenseAlreadyAllocatedException.class)
                .hasMessageContaining("already holds a license key");
    }
}
