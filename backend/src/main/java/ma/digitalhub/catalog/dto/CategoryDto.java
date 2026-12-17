package ma.digitalhub.catalog.dto;

import ma.digitalhub.catalog.Category;

import java.math.BigDecimal;
import java.util.UUID;

public record CategoryDto(
        UUID id,
        String slug,
        String name,
        String description,
        BigDecimal commissionRatePct,
        int position
) {
    public static CategoryDto from(Category c) {
        return new CategoryDto(c.getId(), c.getSlug(), c.getName(), c.getDescription(),
                c.getCommissionRatePct(), c.getPosition());
    }
}
