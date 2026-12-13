package in.anobyt.dataservice.problems;

import io.swagger.v3.oas.annotations.media.Schema;
import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.problems.ProblemSubmission.Status;
import in.anobyt.dataservice.problems.ProblemSubmission.Verdict;
import in.anobyt.dataservice.security.AuthUser;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProblemService {

    private static final int MAX_PENDING_PROBLEMS = 20;

    private final MongoTemplate mongo;
    private final CompilerClient compiler;
    private final ActivityService activities;

    public record ProblemSummary(String id, String title, Problem.Difficulty difficulty, List<String> topics, boolean solved) {
    }

    /** Hidden test cases are never part of it. */
    public record ProblemView(String id, String title, String statement, Problem.Difficulty difficulty, List<String> topics,
                              String inputFormat, String outputFormat, String constraints, List<Problem.Example> examples,
                              Map<String, String> starterCode, String authorName, Problem.Status status, boolean solved) {
    }

    @Schema(name = "SolutionRequest")
    public record SubmitRequest(
            @NotBlank @Pattern(regexp = "c|cpp|java|python|javascript", message = "must be c, cpp, java, python or javascript") String language,
            @NotBlank @Size(max = 65536) String code) {
    }

    public record ProblemStats(long solved, long attempted, long submissions, Map<Problem.Difficulty, Long> solvedByDifficulty) {
    }

    public PageResponse<ProblemSummary> list(String userId, Problem.Difficulty difficulty, String topic, String q, int page, int size) {
        Criteria criteria = Criteria.where("status").is(Problem.Status.PUBLISHED);
        if (difficulty != null) {
            criteria.and("difficulty").is(difficulty);
        }
        if (topic != null) {
            criteria.and("topics").is(topic);
        }
        if (q != null && !q.isBlank()) {
            criteria.and("title").regex(java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(q.strip()), java.util.regex.Pattern.CASE_INSENSITIVE));
        }
        Set<String> solved = new HashSet<>(solvedIds(userId));
        return PageResponse.find(mongo, Query.query(criteria), Problem.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
                .map(p -> new ProblemSummary(p.getId(), p.getTitle(), p.getDifficulty(), p.getTopics(), solved.contains(p.getId())));
    }

    public ProblemView get(String userId, String id) {
        Problem p = requireVisible(userId, id);
        return new ProblemView(p.getId(), p.getTitle(), p.getStatement(), p.getDifficulty(), p.getTopics(), p.getInputFormat(),
                p.getOutputFormat(), p.getConstraints(), p.getExamples(), p.getStarterCode(), p.getAuthorName(), p.getStatus(),
                solvedIds(userId).contains(id));
    }

    // ---- problems added by students -------------------------------------------------------------------

    public Problem add(AuthUser user, Problem problem) {
        if (mongo.count(Query.query(Criteria.where("authorId").is(user.id()).and("status").is(Problem.Status.PENDING_REVIEW)), Problem.class) >= MAX_PENDING_PROBLEMS) {
            throw ApiException.conflict("TOO_MANY_PENDING", "Please wait until your earlier problems have been reviewed");
        }
        problem.setStatus(Problem.Status.PENDING_REVIEW);
        problem.setAuthorId(user.id());
        problem.setAuthorName(user.name());
        Problem saved = mongo.insert(problem);
        activities.record(user.id(), ActivityType.PROBLEM_ADDED, "Added problem " + saved.getTitle(), saved.getId());
        return saved;
    }

    public PageResponse<Problem> added(String userId, int page, int size) {
        return PageResponse.find(mongo, Query.query(Criteria.where("authorId").is(userId)), Problem.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    /** Editing sends a rejected problem back to review. Published problems can only be changed by administrators. */
    public Problem updateOwn(String userId, String id, Problem incoming) {
        Problem existing = requireOwnUnpublished(userId, id);
        incoming.setId(existing.getId());
        incoming.setVersion(existing.getVersion());
        incoming.setCreatedAt(existing.getCreatedAt());
        incoming.setAuthorId(existing.getAuthorId());
        incoming.setAuthorName(existing.getAuthorName());
        incoming.setStatus(Problem.Status.PENDING_REVIEW);
        return mongo.save(incoming);
    }

    public void deleteOwn(String userId, String id) {
        mongo.remove(requireOwnUnpublished(userId, id));
    }

    // ---- attempts -------------------------------------------------------------------------------------

    public ProblemSubmission submit(AuthUser user, String problemId, SubmitRequest request) {
        if (!compiler.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "JUDGE_UNAVAILABLE", "Submissions are not available right now");
        }
        Problem problem = requireVisible(user.id(), problemId);
        if (mongo.exists(Query.query(Criteria.where("userId").is(user.id()).and("status").in(Status.QUEUED, Status.RUNNING)), ProblemSubmission.class)) {
            throw ApiException.conflict("SUBMISSION_RUNNING", "Please wait until your previous submission has been judged");
        }
        ProblemSubmission submission = new ProblemSubmission();
        submission.setUserId(user.id());
        submission.setProblemId(problemId);
        submission.setProblemTitle(problem.getTitle());
        submission.setLanguage(request.language());
        submission.setCode(request.code());
        submission.setStatus(Status.QUEUED);
        submission.setTotalTests(problem.getTestCases().size());
        submission = mongo.insert(submission);
        activities.record(user.id(), ActivityType.PROBLEM_ATTEMPTED, "Attempted " + problem.getTitle(), problemId);
        return submission;
    }

    public ProblemSubmission submission(String userId, String id) {
        ProblemSubmission s = mongo.findOne(Query.query(Criteria.where("id").is(id).and("userId").is(userId)), ProblemSubmission.class);
        if (s == null) {
            throw ApiException.notFound("SUBMISSION_NOT_FOUND", "Submission not found");
        }
        return s;
    }

    public PageResponse<ProblemSubmission> submissions(String userId, String problemId, int page, int size) {
        Criteria criteria = Criteria.where("userId").is(userId);
        if (problemId != null) {
            criteria.and("problemId").is(problemId);
        }
        Query query = Query.query(criteria);
        query.fields().exclude("code");
        return PageResponse.find(mongo, query, ProblemSubmission.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public ProblemStats stats(String userId) {
        List<String> solved = solvedIds(userId);
        Map<Problem.Difficulty, Long> byDifficulty = new java.util.EnumMap<>(Problem.Difficulty.class);
        for (Problem.Difficulty d : Problem.Difficulty.values()) {
            byDifficulty.put(d, mongo.count(Query.query(Criteria.where("id").in(solved).and("difficulty").is(d)), Problem.class));
        }
        Query mine = Query.query(Criteria.where("userId").is(userId));
        return new ProblemStats(solved.size(), mongo.findDistinct(mine, "problemId", ProblemSubmission.class, String.class).size(),
                mongo.count(mine, ProblemSubmission.class), byDifficulty);
    }

    private List<String> solvedIds(String userId) {
        return mongo.findDistinct(Query.query(Criteria.where("userId").is(userId).and("verdict").is(Verdict.ACCEPTED)),
                "problemId", ProblemSubmission.class, String.class);
    }

    /** Authors can open and test their own problems before they are published. */
    private Problem requireVisible(String userId, String id) {
        Problem p = mongo.findById(id, Problem.class);
        if (p == null || (p.getStatus() != Problem.Status.PUBLISHED && !userId.equals(p.getAuthorId()))) {
            throw ApiException.notFound("PROBLEM_NOT_FOUND", "Problem not found");
        }
        return p;
    }

    private Problem requireOwnUnpublished(String userId, String id) {
        Problem p = mongo.findById(id, Problem.class);
        if (p == null || !userId.equals(p.getAuthorId())) {
            throw ApiException.notFound("PROBLEM_NOT_FOUND", "Problem not found");
        }
        if (p.getStatus() != Problem.Status.PENDING_REVIEW && p.getStatus() != Problem.Status.REJECTED) {
            throw ApiException.conflict("PROBLEM_PUBLISHED", "Published problems can only be changed by administrators");
        }
        return p;
    }
}
