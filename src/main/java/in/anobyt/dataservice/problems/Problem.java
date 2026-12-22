package in.anobyt.dataservice.problems;

import com.fasterxml.jackson.annotation.JsonProperty;
import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** A coding problem. Students may add problems too; those become public after an administrator approved them. */
@Getter
@Setter
@Document("problems")
@CompoundIndex(def = "{'status': 1, 'difficulty': 1}")
@CompoundIndex(def = "{'authorId': 1, 'createdAt': -1}")
public class Problem extends BaseDocument {

    /** 1, 2, 3 ... given when the problem is first published, and never reused. See {@link ProblemNumbers}. */
    @Indexed(unique = true, sparse = true)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer number;
    @NotBlank
    @Size(max = 150)
    private String title;
    @NotBlank
    @Size(max = 20000)
    private String statement;
    @NotNull
    private Difficulty difficulty;
    @Size(max = 10)
    private List<@NotBlank @Size(max = 50) String> topics = List.of();
    @Size(max = 4000)
    private String inputFormat;
    @Size(max = 4000)
    private String outputFormat;
    @Size(max = 4000)
    private String constraints;
    /** Shown to students. */
    @Valid
    @Size(max = 5)
    private List<Example> examples = List.of();
    /**
     * Used for judging, visible ones first. Those with {@code visible: true} are shown to students, who can run them
     * before submitting; the others stay hidden. Ten at most, because the compiler service runs on a small shared machine.
     */
    @Valid
    @NotEmpty
    @Size(max = 10)
    private List<TestCase> testCases = List.of();
    /** Starter code by language: c, cpp, java, python, javascript. */
    @Size(max = 5)
    private Map<String, @Size(max = 10000) String> starterCode = Map.of();

    /** The same problem on LeetCode, if the author knows it. */
    @Size(max = 300)
    @Pattern(regexp = "https://(www\\.)?leetcode\\.com/problems/[A-Za-z0-9-]+(/.*)?",
            message = "must be a link like https://leetcode.com/problems/two-sum/")
    private String leetcodeUrl;
    /** Explanation of the solution. Text only. */
    @Size(max = 20000)
    private String editorial;
    /** Only members of this batch see the problem. Empty: every signed-in user. Set by administrators only. */
    @Indexed
    private String batchId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Status status;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String authorId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String authorName;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String reviewNote;

    /** Forms send an empty text when the field is left blank. */
    public void setLeetcodeUrl(String leetcodeUrl) {
        this.leetcodeUrl = leetcodeUrl == null || leetcodeUrl.isBlank() ? null : leetcodeUrl.strip();
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId == null || batchId.isBlank() ? null : batchId;
    }

    public void setEditorial(String editorial) {
        this.editorial = editorial == null || editorial.isBlank() ? null : editorial;
    }

    public record Example(@Size(max = 4000) String input, @NotNull @Size(max = 4000) String output, @Size(max = 2000) String explanation) {
    }

    /** {@code visible}: shown to students. Missing means hidden, so test cases added before this field stay hidden. */
    public record TestCase(@Size(max = 20000) String input, @NotNull @Size(max = 20000) String expectedOutput, Boolean visible) {

        public boolean shown() {
            return Boolean.TRUE.equals(visible);
        }
    }

    /** Visible test cases first, so that a student meets a failure they can see before a hidden one. */
    public List<TestCase> judgingOrder() {
        return testCases.stream().sorted(Comparator.comparing(t -> !t.shown())).toList();
    }

    public List<TestCase> visibleTestCases() {
        return testCases.stream().filter(TestCase::shown).toList();
    }

    public enum Difficulty {
        EASY, MEDIUM, HARD
    }

    public enum Status {
        PENDING_REVIEW, PUBLISHED, REJECTED, ARCHIVED
    }
}
