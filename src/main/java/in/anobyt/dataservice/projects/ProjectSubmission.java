package in.anobyt.dataservice.projects;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Getter
@Setter
@Document("project_submissions")
public class ProjectSubmission extends BaseDocument {

    @Indexed
    private String assignmentId;
    private String userId;
    private String projectId;
    private String repositoryUrl;
    private String deployedUrl;
    private String notes;
    private List<String> attachments = List.of();
    private boolean reviewed;
}
