package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.StudentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Makes sure the caller has a student profile, so administrators can find them, and turns invites for their email address
 * into memberships before batches, problems or announcements are read.
 */
@Component
@RequiredArgsConstructor
public class BatchInviteInterceptor implements HandlerInterceptor {

    private final BatchService batches;
    private final StudentService students;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            AuthUser user = AuthUser.from(token);
            students.getOrCreate(user);
            batches.acceptInvites(user);
        }
        return true;
    }
}
