package ma.digitalhub.catalog.dto;

import ma.digitalhub.catalog.DeliveryType;
import ma.digitalhub.catalog.Product;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ProductSummaryDto(
        UUID id,
        String title,
        String slug,
        String summary,
        BigDecimal priceAmount,
        String currency,
        DeliveryType deliveryType,
        String categorySlug,
        String categoryName,
        String storeName,
        String storeSlug,
        ProductStatusDto status,
        OffsetDateTime createdAt
) {
    public static ProductSummaryDto from(Product p) {
        return new ProductSummaryDto(
                p.getId(),
                p.getTitle(),
                p.getSlug(),
                p.getSummary(),
                p.getPriceAmount(),
                p.getCurrency(),
                p.getDeliveryType(),
                p.getCategory().getSlug(),
                p.getCategory().getName(),
                p.getStore().getName(),
                p.getStore().getSlug(),
                ProductStatusDto.valueOf(p.getStatus().name()),
                p.getCreatedAt());
    }

    public enum ProductStatusDto {
        DRAFT, PENDING_REVIEW, ACTIVE, REJECTED, DELISTED, ARCHIVED
    }
}
