package in.anobyt.dataservice.mcqs;

import com.fasterxml.jackson.annotation.JsonProperty;
import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.common.ChoiceRules;
import in.anobyt.dataservice.problems.Problem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

/**
 * A multiple-choice question of the question bank. No code is run for it. It is added, reviewed and shared with batches
 * in the same way as a coding {@link Problem}.
 */
@Getter
@Setter
@Document("mcqs")
@CompoundIndex(def = "{'status': 1, 'difficulty': 1}")
@CompoundIndex(def = "{'authorId': 1, 'createdAt': -1}")
public class Mcq extends BaseDocument {

    @NotBlank
    @Size(max = 10000)
    private String question;
    @Size(max = 500)
    private String imageUrl;
    @NotNull
    private Type type = Type.SINGLE_CHOICE;
    @Valid
    @NotEmpty
    @Size(min = 2, max = 10)
    private List<@NotNull Option> options = List.of();
    /** Keys of the correct options. Students get them only after a correct answer. */
    @NotEmpty
    @Size(max = 10)
    private List<@NotBlank String> correctOptions = List.of();
    /** Shown together with the correct options. */
    @Size(max = 10000)
    private String explanation;
    @NotNull
    private Problem.Difficulty difficulty;
    @Size(max = 10)
    private List<@NotBlank @Size(max = 50) String> topics = List.of();
    /** Only members of this batch see the question. Empty: every signed-in user. Set by administrators only. */
    @Indexed
    private String batchId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Problem.Status status;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String authorId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String authorName;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String reviewNote;

    /** Forms send an empty text when the field is left blank. */
    public void setBatchId(String batchId) {
        this.batchId = batchId == null || batchId.isBlank() ? null : batchId;
    }

    void requireValidAnswerKey() {
        ChoiceRules.check(options.stream().map(Option::key).toList(), correctOptions, type == Type.SINGLE_CHOICE, question);
    }

    public record Option(@NotBlank @Size(max = 10) String key, @NotBlank @Size(max = 2000) String text) {
    }

    public enum Type {
        SINGLE_CHOICE, MULTIPLE_CHOICE
    }
}
