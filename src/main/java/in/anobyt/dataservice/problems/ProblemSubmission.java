package in.anobyt.dataservice.problems;

import in.anobyt.dataservice.common.BaseDocument;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Setter
@Document("problem_submissions")
@CompoundIndex(def = "{'status': 1, 'createdAt': 1}")
@CompoundIndex(def = "{'userId': 1, 'createdAt': -1}")
@CompoundIndex(def = "{'userId': 1, 'problemId': 1, 'verdict': 1}")
@CompoundIndex(name = "one_per_test_answer", def = "{'attemptId': 1, 'questionId': 1}", unique = true,
        partialFilter = "{'attemptId': {'$exists': true}}")
public class ProblemSubmission extends BaseDocument {

    private String userId;
    private String problemId;
    private String problemTitle;
    private String language;
    private String code;
    private Status status;
    /** Present once status is DONE. */
    private Verdict verdict;
    private int passedTests;
    private int totalTests;
    private Long maxTimeMs;
    /** Compiler or runtime error output of the first failing test, shortened. */
    private String message;
    /** The first test case that did not pass, so the student can run it themselves. Not kept for code written in a test. */
    private FailedTest failedTest;
    private Instant judgingStartedAt;
    private Instant judgedAt;
    /** Only for code written in a test: the test attempt and the question of the test. */
    private String attemptId;
    private String questionId;
    /** How often a test answer was judged again because the compiler service was not available. */
    @JsonIgnore
    private int retries;

    public enum Status {
        QUEUED, RUNNING, DONE
    }

    /**
     * {@code number}: position in judging order, from 1. {@code hidden}: not one of the visible test cases. Texts longer
     * than {@link #MAX_SHOWN} characters are cut, and {@code truncated} is set.
     */
    public record FailedTest(int number, boolean hidden, String input, String expectedOutput, String actualOutput, boolean truncated) {

        public static final int MAX_SHOWN = 5000;

        static FailedTest of(int number, Problem.TestCase test, String actualOutput) {
            String actual = actualOutput == null ? "" : actualOutput;
            String input = test.input() == null ? "" : test.input();
            boolean truncated = input.length() > MAX_SHOWN || test.expectedOutput().length() > MAX_SHOWN || actual.length() > MAX_SHOWN;
            return new FailedTest(number, !test.shown(), cut(input), cut(test.expectedOutput()), cut(actual), truncated);
        }

        private static String cut(String text) {
            return text.length() > MAX_SHOWN ? text.substring(0, MAX_SHOWN) : text;
        }
    }

    public enum Verdict {
        ACCEPTED, WRONG_ANSWER, ERROR, TIME_LIMIT_EXCEEDED, MEMORY_LIMIT_EXCEEDED, JUDGE_UNAVAILABLE
    }
}
