package in.anobyt.dataservice.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;

/**
 * Accepts {@code Authorization: <token>} and {@code Authorization: Bearer <token>}, like the Machine Token
 * Service. Public endpoints ignore the header, so a stale token never blocks the public website.
 */
public class AuthorizationHeaderTokenResolver implements BearerTokenResolver {

    private static final String BEARER_PREFIX = "bearer ";

    @Override
    public String resolve(HttpServletRequest request) {
        if (PublicEndpoints.MATCHER.matches(request)) {
            return null;
        }
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || header.isBlank()) {
            return null;
        }
        String value = header.strip();
        if (value.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            value = value.substring(BEARER_PREFIX.length()).strip();
        }
        return value.isEmpty() ? "invalid" : value;
    }
}
