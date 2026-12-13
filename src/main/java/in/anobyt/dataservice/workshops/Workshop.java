package in.anobyt.dataservice.workshops;

import com.fasterxml.jackson.annotation.JsonProperty;
import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Document("workshops")
@CompoundIndex(def = "{'status': 1, 'startsAt': 1}")
public class Workshop extends BaseDocument {

    @NotBlank
    private String title;
    private String description;
    private String topic;
    private String mentorId;
    /** Name of a guest speaker, if it is not a mentor. */
    private String speaker;
    private List<String> categoryCodes = List.of();
    @NotNull
    private Instant startsAt;
    @Min(5)
    @Max(1440)
    private int durationMinutes;
    /** Null = unlimited. */
    @Min(1)
    private Integer capacity;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private int registeredCount;
    @NotNull
    private Access access = Access.STANDARD;
    /** These three are visible to registered students only. */
    private String meetingUrl;
    private String recordingUrl;
    @Valid
    private List<Material> materials = List.of();
    @NotNull
    private Status status = Status.DRAFT;

    public Instant endsAt() {
        return startsAt.plus(Duration.ofMinutes(durationMinutes));
    }

    public record Material(@NotBlank String title, @NotBlank String url) {
    }

    /** FREE: every signed-in user. STANDARD: WORKSHOPS entitlement. ADVANCED: ADVANCED_WORKSHOPS entitlement. */
    public enum Access {
        FREE, STANDARD, ADVANCED
    }

    public enum Status {
        DRAFT, PUBLISHED, COMPLETED, CANCELLED
    }
}
