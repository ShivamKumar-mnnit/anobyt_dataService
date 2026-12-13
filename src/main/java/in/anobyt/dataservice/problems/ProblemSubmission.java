package in.anobyt.dataservice.problems;

import in.anobyt.dataservice.common.BaseDocument;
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
    private Instant judgingStartedAt;
    private Instant judgedAt;

    public enum Status {
        QUEUED, RUNNING, DONE
    }

    public enum Verdict {
        ACCEPTED, WRONG_ANSWER, ERROR, TIME_LIMIT_EXCEEDED, MEMORY_LIMIT_EXCEEDED, JUDGE_UNAVAILABLE
    }
}
