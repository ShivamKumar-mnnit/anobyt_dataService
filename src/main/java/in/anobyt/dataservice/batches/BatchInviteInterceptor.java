package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.security.AuthUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Turns invites for the caller's email address into memberships before batches or problems are read. */
@Component
@RequiredArgsConstructor
public class BatchInviteInterceptor implements HandlerInterceptor {

    private final BatchService batches;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            batches.acceptInvites(AuthUser.from(token));
        }
        return true;
    }
}
