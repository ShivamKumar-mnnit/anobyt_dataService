package in.anobyt.dataservice.projects;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Getter
@Setter
@Document("project_reviews")
public class ProjectReview extends BaseDocument {

    @Indexed
    private String assignmentId;
    @Indexed(unique = true)
    private String submissionId;
    private String mentorId;
    private String mentorName;
    private Decision decision;
    private Integer rating;
    private String feedback;
    private List<String> improvements = List.of();

    public enum Decision {
        APPROVED, CHANGES_REQUESTED
    }
}
