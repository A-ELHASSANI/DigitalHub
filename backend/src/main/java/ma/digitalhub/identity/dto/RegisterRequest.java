package ma.digitalhub.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Password policy: min 10 chars, at least one letter and one digit.
 * (Deliberately not "complex composition" theater — length first, checkable
 * against the OWASP authentication cheat sheet.)
 */
public record RegisterRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 10, max = 72)
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                 message = "must contain at least one letter and one digit")
        String password,
        @NotBlank @Size(max = 120) String fullName,
        @Size(max = 30) String phone
) {
}
