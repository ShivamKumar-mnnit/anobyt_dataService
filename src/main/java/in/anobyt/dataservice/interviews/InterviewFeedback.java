package in.anobyt.dataservice.interviews;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Getter
@Setter
@Document("interview_feedback")
public class InterviewFeedback extends BaseDocument {

    @Indexed(unique = true)
    private String interviewId;
    @Indexed
    private String studentId;
    private String mentorId;
    private String mentorName;
    private int overallRating;
    private List<InterviewController.Criterion> criteria = List.of();
    private String strengths;
    private String improvements;
    private String summary;
}
