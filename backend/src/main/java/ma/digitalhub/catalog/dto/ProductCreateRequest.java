package ma.digitalhub.catalog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductCreateRequest(
        @NotBlank @Size(min = 3, max = 160) String title,
        @NotNull UUID categoryId,
        @NotNull @DecimalMin(value = "0.00") BigDecimal priceAmount,
        @Pattern(regexp = "^[A-Z]{3}$", message = "ISO-4217 currency code (e.g. MAD)")
        String currency,
        @NotNull DeliveryTypeDto deliveryType,
        @Size(max = 300) String summary,
        @NotBlank @Size(min = 10, max = 5000) String description,
        UUID storeId
) {
    public enum DeliveryTypeDto {
        FILE, LICENSE_KEY
    }
}
