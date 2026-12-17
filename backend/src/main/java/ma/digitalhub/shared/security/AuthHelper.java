package ma.digitalhub.shared.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Static helper for controllers to read the authenticated principal.
 */
public final class AuthHelper {

    private AuthHelper() {
    }

    /** @return the authenticated principal or null (anonymous). */
    public static AppPrincipal current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AppPrincipal principal) {
            return principal;
        }
        return null;
    }

    /** @throws IllegalStateException when called on an unauthenticated route. */
    public static AppPrincipal requireCurrent() {
        AppPrincipal principal = current();
        if (principal == null) {
            throw new IllegalStateException("No authenticated principal on this route");
        }
        return principal;
    }
}
