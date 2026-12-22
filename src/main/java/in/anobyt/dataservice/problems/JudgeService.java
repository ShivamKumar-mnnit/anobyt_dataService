package in.anobyt.dataservice.problems;

import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.problems.ProblemSubmission.Status;
import in.anobyt.dataservice.problems.ProblemSubmission.Verdict;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * Judges queued submissions one after the other. The queue is the database collection, so nothing is lost on a
 * restart, and the compiler service is never flooded.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JudgeService {

    private static final Duration STUCK_AFTER = Duration.ofMinutes(10);
    private static final int BUSY_RETRIES = 20;
    private static final Duration BUSY_WAIT = Duration.ofSeconds(5);

    private final MongoTemplate mongo;
    private final CompilerClient compiler;
    private final ActivityService activities;

    public void judgeQueued() {
        if (!compiler.isConfigured()) {
            return;
        }
        for (ProblemSubmission next = claim(); next != null; next = claim()) {
            judge(next);
        }
    }

    /** Submissions whose judging was interrupted by a restart go back to the queue. */
    public void requeueInterrupted() {
        mongo.updateMulti(Query.query(Criteria.where("status").is(Status.RUNNING)
                        .and("judgingStartedAt").lt(Instant.now().minus(STUCK_AFTER))),
                new Update().set("status", Status.QUEUED), ProblemSubmission.class);
    }

    private ProblemSubmission claim() {
        return mongo.findAndModify(Query.query(Criteria.where("status").is(Status.QUEUED)).with(Sort.by("createdAt")),
                new Update().set("status", Status.RUNNING).set("judgingStartedAt", Instant.now()),
                FindAndModifyOptions.options().returnNew(true), ProblemSubmission.class);
    }

    private void judge(ProblemSubmission s) {
        Verdict verdict = Verdict.ACCEPTED;
        String message = null;
        int passed = 0;
        long maxTime = 0;
        ProblemSubmission.FailedTest failed = null;
        Problem problem = mongo.findById(s.getProblemId(), Problem.class);
        try {
            if (problem == null) {
                throw new IllegalStateException("Problem was deleted");
            }
            for (Problem.TestCase test : problem.judgingOrder()) {
                CompilerClient.RunResult run = runPatiently(s.getLanguage(), s.getCode(), test.input());
                maxTime = Math.max(maxTime, run.executionTimeMs());
                verdict = verdict(run, test.expectedOutput());
                if (verdict != Verdict.ACCEPTED) {
                    message = verdict == Verdict.WRONG_ANSWER ? null : shorten(run.stderr());
                    // In a test the hidden cases must stay secret: no failed case for answers given there.
                    if (s.getAttemptId() == null) {
                        failed = ProblemSubmission.FailedTest.of(passed + 1, test, run.stdout());
                    }
                    break;
                }
                passed++;
            }
        } catch (RuntimeException e) {
            log.error("Could not judge submission {}", s.getId(), e);
            verdict = Verdict.JUDGE_UNAVAILABLE;
            message = "Your code could not be judged right now. Please submit it again later";
        }
        mongo.updateFirst(Query.query(Criteria.where("id").is(s.getId())), new Update().set("status", Status.DONE)
                .set("verdict", verdict).set("passedTests", passed).set("maxTimeMs", maxTime).set("message", message)
                .set("failedTest", failed).set("judgedAt", Instant.now()), ProblemSubmission.class);
        if (verdict == Verdict.ACCEPTED) {
            activities.recordOnce("solved:" + s.getUserId() + ":" + s.getProblemId(), s.getUserId(), ActivityType.PROBLEM_SOLVED,
                    "Solved " + s.getProblemTitle(), s.getProblemId());
        }
    }

    private CompilerClient.RunResult runPatiently(String language, String code, String input) {
        for (int attempt = 0; attempt < BUSY_RETRIES; attempt++) {
            try {
                return compiler.run(language, code, input);
            } catch (CompilerClient.BusyException busy) {
                try {
                    Thread.sleep(BUSY_WAIT.toMillis());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while judging", e);
                }
            }
        }
        throw new IllegalStateException("Compiler service is busy");
    }

    static Verdict verdict(CompilerClient.RunResult run, String expected) {
        return switch (run.status() == null ? "" : run.status()) {
            case "SUCCESS" -> normalize(run.stdout()).equals(normalize(expected)) ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
            case "TIMEOUT", "TIME_LIMIT_EXCEEDED" -> Verdict.TIME_LIMIT_EXCEEDED;
            case "MEMORY_LIMIT_EXCEEDED" -> Verdict.MEMORY_LIMIT_EXCEEDED;
            default -> Verdict.ERROR;
        };
    }

    /** Ignores trailing spaces and blank lines at the end, like most online judges. */
    private static String normalize(String output) {
        return output == null ? "" : output.replace("\r", "").replaceAll("[ \\t]+(?=\\n|$)", "").stripTrailing();
    }

    private static String shorten(String text) {
        return text == null ? null : text.substring(0, Math.min(text.length(), 2000));
    }
}
