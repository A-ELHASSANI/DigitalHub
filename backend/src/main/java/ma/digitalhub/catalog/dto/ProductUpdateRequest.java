package ma.digitalhub.catalog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Partial update: null fields keep their current value.
 */
public record ProductUpdateRequest(
        @Size(min = 3, max = 160) String title,
        UUID categoryId,
        @DecimalMin("0.00") BigDecimal priceAmount,
        @Size(max = 300) String summary,
        @Size(min = 10, max = 5000) String description
) {
}
