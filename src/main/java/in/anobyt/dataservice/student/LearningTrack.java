package in.anobyt.dataservice.student;

import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

/** An exam- or goal-specific track inside a student category, e.g. JEE_ADVANCED or SSC. */
@Getter
@Setter
@Document("learning_tracks")
public class LearningTrack extends BaseDocument {

    @NotBlank
    @Pattern(regexp = "[A-Z0-9_]{2,40}", message = "must be upper-case letters, digits and underscores")
    @Indexed(unique = true)
    private String code;
    @NotBlank
    @Indexed
    private String categoryCode;
    @NotBlank
    private String name;
    private String description;
    private List<String> focusAreas = List.of();
    private int sortOrder;
    private boolean active = true;
}
