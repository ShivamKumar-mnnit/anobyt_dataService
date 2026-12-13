package in.anobyt.dataservice.doubts;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Document("doubts")
@CompoundIndex(def = "{'userId': 1, 'createdAt': -1}")
@CompoundIndex(def = "{'mentorId': 1, 'status': 1}")
public class Doubt extends BaseDocument {

    private String userId;
    private String studentName;
    private String categoryCode;
    private String subject;
    private String topic;
    private String title;
    private String description;
    private List<String> attachments = List.of();
    private Priority priority;
    private Status status;
    private String mentorId;
    private String mentorName;
    private List<Reply> replies = new ArrayList<>();
    private Instant resolvedAt;
    private Integer rating;

    public record Reply(String authorId, String authorName, boolean fromMentor, String text, List<String> attachments, Instant at) {
    }

    /** Declared from low to high; stored as rank as well, so the mentor queue can be sorted. */
    public enum Priority {
        NORMAL, HIGH
    }

    public enum Status {
        OPEN, ASSIGNED, ANSWERED, RESOLVED
    }
}
