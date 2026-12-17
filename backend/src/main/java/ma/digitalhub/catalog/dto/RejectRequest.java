package ma.digitalhub.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Moderation rejection reason (always communicated to the seller). */
public record RejectRequest(
        @NotBlank @Size(max = 500) String reason
) {
}
