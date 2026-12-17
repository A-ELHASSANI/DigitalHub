package ma.digitalhub.shared.security;

import java.util.Set;
import java.util.UUID;

/**
 * Authenticated principal embedded in the JWT and the SecurityContext.
 *
 * @param userId  stable user id (subject)
 * @param email  login email
 * @param roles  role names WITHOUT the ROLE_ prefix (e.g. SELLER)
 */
public record AppPrincipal(UUID userId, String email, Set<String> roles) {

    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
