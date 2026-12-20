package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Getter
@Setter
@Document("test_results")
@CompoundIndex(def = "{'userId': 1, 'createdAt': -1}")
@CompoundIndex(def = "{'testId': 1, 'score': -1}")
public class TestResult extends BaseDocument {

    @Indexed(unique = true)
    private String attemptId;
    private String userId;
    private String testId;
    private String testTitle;
    private double score;
    private double maxScore;
    private double percentage;
    private int correct;
    private int wrong;
    private int unattempted;
    /** True while code is being judged. Score and rank are preliminary until then. */
    private boolean judging;
    /** Coding questions that are still being judged. */
    private int pending;
    /** Correct answers as a percentage of attempted questions. */
    private double accuracy;
    private long timeTakenSeconds;
    private List<TopicScore> topics = List.of();
    private List<QuestionResult> questions = List.of();

    public record TopicScore(String subject, String topic, int total, int correct, int wrong) {
    }

    public record QuestionResult(String questionId, Outcome outcome, double marks) {
    }

    public enum Outcome {
        CORRECT, WRONG, UNATTEMPTED, PENDING
    }
}
