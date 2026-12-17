package ma.digitalhub.shared.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Writes the canonical JSON error body for 401/403 (used by both the entry
 * point and the access-denied handler) and provides static access to the
 * current principal for controllers.
 */
@Component
public class AuthResponses {

    public static void writeError(HttpServletResponse response, int status,
                                  String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String body = """
                {"timestamp":"%s","status":%d,"code":"%s","message":"%s"}
                """.formatted(java.time.OffsetDateTime.now(), status, code, message);
        response.getWriter().write(body);
    }

    public static void unauthorized(HttpServletResponse response,
                                    AuthenticationException exception) throws IOException {
        writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                "UNAUTHENTICATED", "Authentication is required");
    }
}
