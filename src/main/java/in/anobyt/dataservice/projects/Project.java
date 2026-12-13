package in.anobyt.dataservice.projects;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.common.PublishStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Getter
@Setter
@Document("projects")
public class Project extends BaseDocument {

    @NotBlank
    private String title;
    @NotBlank
    private String summary;
    private String description;
    @NotNull
    private Difficulty difficulty;
    private List<String> categoryCodes = List.of();
    private List<String> techStack = List.of();
    private List<String> requirements = List.of();
    @Valid
    private List<Milestone> milestones = List.of();
    /** Starter code, architecture notes, deployment guides. Visible to enrolled students only. */
    @Valid
    private List<Material> materials = List.of();
    /** Premium projects use one INDUSTRY_PROJECTS unit per enrollment. */
    private boolean premium = true;
    @NotNull
    private PublishStatus status = PublishStatus.DRAFT;

    public record Milestone(@NotBlank String key, @NotBlank String title, String description) {
    }

    public record Material(@NotBlank String title, @NotBlank String url, String description) {
    }

    public enum Difficulty {
        BEGINNER, INTERMEDIATE, ADVANCED
    }
}
