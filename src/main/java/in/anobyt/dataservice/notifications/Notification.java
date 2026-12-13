package in.anobyt.dataservice.notifications;

import com.fasterxml.jackson.annotation.JsonIgnore;
import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Setter
@Document("notifications")
@CompoundIndex(def = "{'userId': 1, 'createdAt': -1}")
public class Notification extends BaseDocument {

    @JsonIgnore
    private String userId;
    private NotificationType type;
    private String title;
    private String message;
    /** Id of the related record (subscription, interview, doubt ...), so the frontend can link to it. */
    private String referenceId;
    private boolean read;
    private Instant readAt;
    /** Set for reminders, so a job that runs twice cannot send the same reminder twice. */
    @JsonIgnore
    @Indexed(unique = true, sparse = true)
    private String dedupeKey;
}
