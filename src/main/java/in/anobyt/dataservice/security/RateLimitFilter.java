package in.anobyt.dataservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed one-minute window per user (or per IP when anonymous). Counters are in memory, which is correct
 * for the single-container deployment; running several replicas would need a shared store.
 */
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final int requestsPerMinute;
    private final JsonErrorWriter errorWriter;

    private volatile long currentMinute;
    private volatile Map<String, AtomicInteger> counters = new ConcurrentHashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/actuator/") || path.startsWith("/api/v1/payments/webhooks/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long minute = System.currentTimeMillis() / 60_000;
        if (minute != currentMinute) {
            synchronized (this) {
                if (minute != currentMinute) {
                    counters = new ConcurrentHashMap<>();
                    currentMinute = minute;
                }
            }
        }
        if (counters.computeIfAbsent(key(request), k -> new AtomicInteger()).incrementAndGet() > requestsPerMinute) {
            response.setHeader("Retry-After", "60");
            errorWriter.write(request, response, 429, "RATE_LIMITED", "Too many requests. Please wait a minute");
            return;
        }
        chain.doFilter(request, response);
    }

    private static String key(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication instanceof JwtAuthenticationToken token
                ? "user:" + token.getName()
                : "ip:" + request.getRemoteAddr();
    }
}
