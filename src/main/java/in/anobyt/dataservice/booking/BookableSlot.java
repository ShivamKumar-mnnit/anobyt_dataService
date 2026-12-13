package in.anobyt.dataservice.booking;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** A time slot offered by a mentor that one student can book. Base of interviews and support sessions. */
@Getter
@Setter
public abstract class BookableSlot extends BaseDocument {

    @NotBlank
    private String title;
    private String description;
    @NotBlank
    private String mentorId;
    @NotNull
    private Instant startsAt;
    @Min(5)
    @Max(480)
    private int durationMinutes;
    /** Empty = all categories. */
    private List<String> categoryCodes = List.of();
    /** Shown only to the student who booked, the mentor and administrators. */
    private String meetingUrl;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Status status = Status.AVAILABLE;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String studentId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String studentName;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String studentNote;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant bookedAt;
    @JsonIgnore
    private String usageId;

    @JsonIgnore
    public abstract String getKind();

    public Instant endsAt() {
        return startsAt.plus(Duration.ofMinutes(durationMinutes));
    }

    public enum Status {
        AVAILABLE, BOOKED, COMPLETED, NO_SHOW, CANCELLED
    }
}
