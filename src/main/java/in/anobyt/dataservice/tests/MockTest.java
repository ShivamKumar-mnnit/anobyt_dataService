package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.common.PublishStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Document("mock_tests")
public class MockTest extends BaseDocument {

    @NotBlank
    private String title;
    private String description;
    private String instructions;
    /** Empty = all categories. */
    private List<String> categoryCodes = List.of();
    /** e.g. JEE_MAIN, SSC_CGL, PLACEMENT. */
    private String exam;
    private String subject;
    @NotNull
    private Type type = Type.TOPIC;
    @Min(1)
    @Max(600)
    private int durationMinutes;
    /** Premium tests use one MOCK_TESTS unit per attempt. */
    private boolean premium = true;
    /** Null = unlimited. */
    @Min(1)
    private Integer maxAttempts;
    /** Show correct answers and explanations with the result. */
    private boolean solutionsVisible = true;
    private Instant availableFrom;
    private Instant availableUntil;
    /** Only members of this batch see the test. Empty: every signed-in user. */
    @Indexed
    private String batchId;
    @NotNull
    private PublishStatus status = PublishStatus.DRAFT;

    public void setBatchId(String batchId) {
        this.batchId = batchId == null || batchId.isBlank() ? null : batchId;
    }

    public enum Type {
        TOPIC, CHAPTER, SUBJECT, FULL_LENGTH, PREVIOUS_YEAR
    }
}
