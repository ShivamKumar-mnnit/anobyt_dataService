package in.anobyt.dataservice.audit;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

@Getter
@AllArgsConstructor
@Document("audit_logs")
@CompoundIndex(def = "{'actorId': 1, 'at': -1}")
public class AuditLog {

    @Id
    private String id;
    private String actorId;
    private String actorEmail;
    /** HTTP method and path for generic admin writes, or a named action such as PLAN_PRICE_CHANGED. */
    private String action;
    private Map<String, Object> details;
    @Indexed
    private Instant at;
}
