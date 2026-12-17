package ma.digitalhub.shared.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Canonical error payload returned by every endpoint on failure.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        OffsetDateTime timestamp,
        int status,
        String code,
        String message,
        Map<String, String> fieldErrors
) {
    public static ApiError of(int status, String code, String message) {
        return new ApiError(OffsetDateTime.now(), status, code, message, null);
    }

    public static ApiError validation(int status, String code, String message, Map<String, String> fieldErrors) {
        return new ApiError(OffsetDateTime.now(), status, code, message, fieldErrors);
    }
}
