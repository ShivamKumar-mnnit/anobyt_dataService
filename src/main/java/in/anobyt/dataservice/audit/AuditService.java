package in.anobyt.dataservice.audit;

import in.anobyt.dataservice.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final MongoTemplate mongo;

    /** Records an action by the signed-in caller ("system" for background jobs). */
    public void record(String action, Map<String, Object> details) {
        String actorId = "system";
        String actorEmail = null;
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            AuthUser user = AuthUser.from(token);
            actorId = user.id();
            actorEmail = user.email();
        }
        mongo.insert(new AuditLog(null, actorId, actorEmail, action, details, Instant.now()));
    }
}
