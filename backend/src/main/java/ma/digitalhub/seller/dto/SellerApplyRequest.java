package ma.digitalhub.seller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SellerApplyRequest(
        @NotBlank @Size(min = 3, max = 80) String displayName,
        @Size(max = 160) String legalName,
        @NotNull IdTypeDto idType,
        @NotBlank @Size(min = 4, max = 80) String idNumber,
        @Pattern(regexp = "^[A-Z]{2}$", message = "ISO 3166-1 alpha-2 code") String country,
        @Size(max = 50) String taxId,
        @Size(max = 30) String phone
) {
    public enum IdTypeDto {
        CIN, PASSPORT, ICE, TAX_ID, OTHER
    }
}
