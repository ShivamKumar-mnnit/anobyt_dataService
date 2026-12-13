package in.anobyt.dataservice.support;

import com.fasterxml.jackson.annotation.JsonProperty;
import in.anobyt.dataservice.booking.BookableSlot;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document("support_sessions")
@CompoundIndex(def = "{'status': 1, 'startsAt': 1}")
@CompoundIndex(def = "{'studentId': 1, 'startsAt': -1}")
@CompoundIndex(def = "{'mentorId': 1, 'startsAt': -1}")
public class SupportSession extends BookableSlot {

    @NotNull
    private Type type;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String mentorNotes;

    @Override
    public String getKind() {
        return type == null ? null : type.name();
    }

    public enum Type {
        DOUBT_SOLVING, PERFORMANCE_REVIEW, MENTORSHIP, CAREER_GUIDANCE, QUARTERLY_REVIEW
    }
}
