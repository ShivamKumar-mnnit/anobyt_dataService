package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Getter
@Setter
@Document("test_questions")
@CompoundIndex(def = "{'testId': 1, 'sortOrder': 1}")
public class TestQuestion extends BaseDocument {

    private String testId;
    private int sortOrder;
    @NotNull
    private Type type = Type.SINGLE_CHOICE;
    /** May be left out with {@code mcqId} or {@code problemId}; it is then taken from there. */
    private String text;
    /** The question of the question bank this one was copied from. */
    private String mcqId;
    /** The coding problem to solve (CODING questions). */
    private String problemId;
    private String imageUrl;
    @Valid
    private List<Option> options = List.of();
    /** Keys of the correct options (choice questions). */
    private List<String> correctOptions = List.of();
    /** For NUMERIC questions. */
    private Double correctNumber;
    @DecimalMin("0")
    private double tolerance;
    @DecimalMin("0")
    private double marks = 1;
    /** Deducted for a wrong answer, as a positive number. */
    @DecimalMin("0")
    private double negativeMarks;
    private String subject;
    private String topic;
    private String explanation;

    public record Option(@NotBlank String key, @NotBlank String text) {
    }

    public enum Type {
        SINGLE_CHOICE, MULTIPLE_CHOICE, NUMERIC, CODING
    }
}
