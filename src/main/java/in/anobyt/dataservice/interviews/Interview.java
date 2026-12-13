package in.anobyt.dataservice.interviews;

import in.anobyt.dataservice.booking.BookableSlot;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document("interviews")
@CompoundIndex(def = "{'status': 1, 'startsAt': 1}")
@CompoundIndex(def = "{'studentId': 1, 'startsAt': -1}")
@CompoundIndex(def = "{'mentorId': 1, 'startsAt': -1}")
public class Interview extends BookableSlot {

    @NotNull
    private Type type;

    @Override
    public String getKind() {
        return type == null ? null : type.name();
    }

    /** School and JEE students use ORAL_PRACTICE, CONCEPT_REVIEW and EXAM_STRATEGY instead of job interviews. */
    public enum Type {
        TECHNICAL, HR, BEHAVIORAL, EXAM_INTERVIEW, ORAL_PRACTICE, CONCEPT_REVIEW, EXAM_STRATEGY
    }
}
