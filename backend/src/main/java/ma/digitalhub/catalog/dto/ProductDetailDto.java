package ma.digitalhub.catalog.dto;

import ma.digitalhub.catalog.DeliveryType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Public product page: adds description, seller info, moderation state (safe
 * for owner/admin) and available license stock (never the keys themselves).
 */
public record ProductDetailDto(
        UUID id,
        String title,
        String slug,
        String summary,
        String description,
        BigDecimal priceAmount,
        String currency,
        DeliveryType deliveryType,
        String categorySlug,
        String categoryName,
        String storeName,
        String storeSlug,
        String storeTagline,
        ProductSummaryDto.ProductStatusDto status,
        String rejectionReason,
        long availableLicenseCount,
        boolean hasDeliverableFile,
        OffsetDateTime createdAt
) {
}
