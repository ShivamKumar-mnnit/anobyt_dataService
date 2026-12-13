package in.anobyt.dataservice.projects;

import com.fasterxml.jackson.annotation.JsonIgnore;
import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Document("project_assignments")
@CompoundIndex(def = "{'userId': 1, 'projectId': 1}", unique = true)
public class ProjectAssignment extends BaseDocument {

    private String userId;
    private String studentName;
    private String projectId;
    private String projectTitle;
    private String mentorId;
    private Status status;
    private Set<String> completedMilestones = new HashSet<>();
    private Instant completedAt;
    @JsonIgnore
    private String usageId;

    public enum Status {
        IN_PROGRESS, SUBMITTED, CHANGES_REQUESTED, COMPLETED
    }
}
