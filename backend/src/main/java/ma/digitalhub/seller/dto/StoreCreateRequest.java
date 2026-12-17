package ma.digitalhub.seller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StoreCreateRequest(
        @NotBlank @Size(min = 3, max = 80) String name,
        @NotBlank @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                message = "lowercase letters, digits and single dashes only")
        @Size(min = 3, max = 90) String slug,
        @Size(max = 160) String tagline,
        @Size(max = 2000) String description
) {
}
