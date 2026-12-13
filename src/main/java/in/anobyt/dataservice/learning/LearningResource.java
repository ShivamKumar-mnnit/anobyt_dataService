package in.anobyt.dataservice.learning;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.common.PublishStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Getter
@Setter
@Document("learning_resources")
public class LearningResource extends BaseDocument {

    @NotBlank
    private String title;
    private String description;
    @NotNull
    private Type type;
    private String url;
    private String content;
    private List<String> categoryCodes = List.of();
    @Indexed
    private String courseId;
    private String subject;
    private String topic;
    /** Premium resources need the LEARNING_RESOURCES entitlement. */
    private boolean premium = true;
    private int sortOrder;
    @NotNull
    private PublishStatus status = PublishStatus.DRAFT;

    public enum Type {
        VIDEO, PDF, ARTICLE, LINK, NOTES, PRACTICE, ASSIGNMENT
    }
}
