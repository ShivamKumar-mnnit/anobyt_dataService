package in.anobyt.dataservice.career;

import com.fasterxml.jackson.annotation.JsonIgnore;
import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.pricing.FeatureKeys;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

/** A student's request to have a resume or an online profile reviewed, with the mentor's feedback. */
@Getter
@Setter
@Document("career_reviews")
@CompoundIndex(def = "{'userId': 1, 'createdAt': -1}")
@CompoundIndex(def = "{'status': 1, 'createdAt': 1}")
public class CareerReview extends BaseDocument {

    private String userId;
    private String studentName;
    private Type type;
    private String url;
    private String fileId;
    private String targetRole;
    private String notes;
    private Status status;
    private String mentorId;
    private String mentorName;
    private Integer score;
    private String feedback;
    private List<String> improvements;
    private Instant reviewedAt;
    @JsonIgnore
    private String usageId;

    public enum Type {
        RESUME(FeatureKeys.RESUME_REVIEW),
        LINKEDIN(FeatureKeys.LINKEDIN_REVIEW),
        GITHUB(FeatureKeys.GITHUB_REVIEW),
        PORTFOLIO(FeatureKeys.GITHUB_REVIEW);

        private final String featureKey;

        Type(String featureKey) {
            this.featureKey = featureKey;
        }

        public String featureKey() {
            return featureKey;
        }
    }

    public enum Status {
        REQUESTED, REVIEWED, WITHDRAWN
    }
}
