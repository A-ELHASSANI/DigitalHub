package ma.digitalhub.catalog.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record LicenseKeyImportRequest(
        @NotEmpty List<String> keys
) {
}
