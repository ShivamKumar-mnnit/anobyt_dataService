package in.anobyt.dataservice.audit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.Set;

/** Logs every successful administrative write, so no admin endpoint can forget to do it. */
@Slf4j
@Component
public class AdminAuditInterceptor implements HandlerInterceptor {

    private static final Set<String> WRITES = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final AuditService auditService;

    public AdminAuditInterceptor(@Lazy AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        if (ex == null && response.getStatus() < 400 && WRITES.contains(request.getMethod())) {
            try {
                auditService.record(request.getMethod() + " " + request.getRequestURI(),
                        Map.of("status", response.getStatus()));
            } catch (RuntimeException e) {
                log.error("Could not write audit log for {} {}", request.getMethod(), request.getRequestURI(), e);
            }
        }
    }
}
