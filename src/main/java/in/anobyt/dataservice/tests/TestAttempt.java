package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** The partial unique index allows only one running attempt per student and test. */
@Getter
@Setter
@Document("test_attempts")
@CompoundIndex(name = "one_running_attempt", def = "{'userId': 1, 'testId': 1}", unique = true,
        partialFilter = "{'status': 'IN_PROGRESS'}")
@CompoundIndex(def = "{'userId': 1, 'createdAt': -1}")
@CompoundIndex(def = "{'status': 1, 'expiresAt': 1}")
public class TestAttempt extends BaseDocument {

    private String userId;
    private String testId;
    private Status status;
    private Instant startedAt;
    private Instant expiresAt;
    private Instant submittedAt;
    /** Answers by question id. Saved while the test is running, so a lost connection loses nothing. */
    private Map<String, Answer> answers = new HashMap<>();
    private String usageId;

    /** {@code options} for choice questions, {@code number} for numeric ones, {@code language} and {@code code} for coding. */
    public record Answer(java.util.List<String> options, Double number,
                         @Pattern(regexp = "c|cpp|java|python|javascript", message = "must be c, cpp, java, python or javascript") String language,
                         @Size(max = 65536) String code) {

        /** Only the part that belongs to this type of question; null if it was not answered. */
        Answer forType(TestQuestion.Type type) {
            return switch (type) {
                case CODING -> code == null || code.isBlank() || language == null ? null : new Answer(null, null, language, code);
                case NUMERIC -> number == null ? null : new Answer(null, number, null, null);
                case SINGLE_CHOICE, MULTIPLE_CHOICE -> options == null || options.isEmpty() ? null : new Answer(options, null, null, null);
            };
        }
    }

    public enum Status {
        IN_PROGRESS, SUBMITTED
    }
}
