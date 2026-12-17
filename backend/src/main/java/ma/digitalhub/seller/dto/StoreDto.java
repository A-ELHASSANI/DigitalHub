package ma.digitalhub.seller.dto;

import ma.digitalhub.seller.Store;
import ma.digitalhub.seller.StoreStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record StoreDto(
        UUID id,
        String name,
        String slug,
        String tagline,
        String description,
        StoreStatus status,
        OffsetDateTime createdAt
) {
    public static StoreDto from(Store store) {
        return new StoreDto(
                store.getId(),
                store.getName(),
                store.getSlug(),
                store.getTagline(),
                store.getDescription(),
                store.getStatus(),
                store.getCreatedAt());
    }
}
