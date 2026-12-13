package in.anobyt.dataservice.learning;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.common.PublishStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Getter
@Setter
@Document("courses")
public class Course extends BaseDocument {

    @NotBlank
    @Indexed
    private String programId;
    @NotBlank
    private String title;
    private String subject;
    private String description;
    @Valid
    private List<Module> modules = List.of();
    private int sortOrder;
    @NotNull
    private PublishStatus status = PublishStatus.DRAFT;

    public record Module(@NotBlank String title, String description, List<String> topics) {
    }
}
