package ma.digitalhub.shared.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed-window, per-IP rate limit on the sensitive auth endpoints
 * (login + register). In-memory on purpose for Increment 1 — swap for Redis
 * when we run more than one node (hardening backlog, ARCHITECTURE.md §9).
 */
@Component
@RequiredArgsConstructor
public class LoginRateLimitFilter extends OncePerRequestFilter {

    private record Window(long resetAtEpochMs, int count) {
    }

    private final ma.digitalhub.shared.config.SecurityProperties props;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        boolean isLogin = path.equals("/api/v1/auth/login");
        boolean isRegister = path.equals("/api/v1/auth/register");
        return !(isLogin || isRegister) || !"POST".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        boolean isLogin = request.getServletPath().equals("/api/v1/auth/login");
        int limit = isLogin ? props.loginRateLimitPerWindow() : props.registerRateLimitPerWindow();
        long windowMs = (isLogin ? props.loginRateWindowSeconds() : props.registerRateWindowSeconds()) * 1000L;

        String clientIp = clientIp(request);
        long now = System.currentTimeMillis();
        String bucketKey = (isLogin ? "login:" : "register:") + clientIp;

        Window current = windows.get(bucketKey);
        if (current == null || current.resetAtEpochMs() <= now) {
            windows.put(bucketKey, new Window(now + windowMs, 1));
        } else if (current.count() >= limit) {
            long retryAfterSec = Math.max(1, (current.resetAtEpochMs() - now) / 1000);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfterSec));
            AuthResponses.writeError(response, 429, "RATE_LIMITED",
                    "Too many attempts — retry in " + retryAfterSec + "s");
            return;
        } else {
            windows.put(bucketKey, new Window(current.resetAtEpochMs(), current.count() + 1));
        }

        // opportunistic cleanup, keeps the map bounded without a background job
        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(e -> e.getValue().resetAtEpochMs() <= now);
        }
        chain.doFilter(request, response);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
