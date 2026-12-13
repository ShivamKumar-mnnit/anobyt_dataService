package in.anobyt.dataservice.security;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Set;
import java.util.stream.Collectors;

/** The caller, taken only from verified token claims. Declare it as a controller parameter to receive it. */
public record AuthUser(String id, String email, String name, Set<String> roles) {

    public static AuthUser from(JwtAuthenticationToken authentication) {
        Jwt jwt = authentication.getToken();
        return new AuthUser(jwt.getSubject(), jwt.getClaimAsString("email"), jwt.getClaimAsString("name"),
                authentication.getAuthorities().stream().map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                        .collect(Collectors.toSet()));
    }

    public boolean isAdmin() {
        return roles.contains("ADMIN") || roles.contains("SUPER_ADMIN");
    }
}
