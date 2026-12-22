package in.anobyt.dataservice.problems;

import io.swagger.v3.oas.annotations.media.Schema;
import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.batches.BatchService;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.problems.ProblemSubmission.Status;
import in.anobyt.dataservice.problems.ProblemSubmission.Verdict;
import in.anobyt.dataservice.security.AuthUser;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProblemService {

    private static final int MAX_PENDING_PROBLEMS = 20;

    private final MongoTemplate mongo;
    private final BatchService batches;
    private final CompilerClient compiler;
    private final ActivityService activities;

    public record ProblemSummary(String id, Integer number, String title, Problem.Difficulty difficulty, List<String> topics, String leetcodeUrl,
                                 boolean hasEditorial, String batchId, boolean solved, boolean done, boolean bookmarked, String note) {
    }

    /** {@code solved}: accepted by the judge. {@code done}: solved, or ticked by the user (for example after LeetCode). */
    public record MarkView(String problemId, boolean solved, boolean done, boolean bookmarked, String note) {
    }

    public record NoteRequest(@NotBlank @Size(max = 5000) String note) {
    }

    /** A test case shown to students. */
    public record SampleTest(String input, String expectedOutput) {
    }

    /** Hidden test cases are never part of it; {@code totalTests} counts them. */
    public record ProblemView(String id, Integer number, String title, String statement, Problem.Difficulty difficulty, List<String> topics,
                              String inputFormat, String outputFormat, String constraints, List<Problem.Example> examples,
                              List<SampleTest> sampleTests, int totalTests,
                              Map<String, String> starterCode, String leetcodeUrl, String editorial, String batchId,
                              String authorName, Problem.Status status, boolean solved, boolean done, boolean bookmarked, String note) {
    }

    @Schema(name = "SolutionRequest")
    public record SubmitRequest(
            @NotBlank @Pattern(regexp = "c|cpp|java|python|javascript", message = "must be c, cpp, java, python or javascript") String language,
            @NotBlank @Size(max = 65536) String code) {
    }

    public record ProblemStats(long solved, long attempted, long submissions, Map<Problem.Difficulty, Long> solvedByDifficulty) {
    }

    /** Problems for everybody and those of the user's batches; with {@code batchId} only those of that batch. */
    public PageResponse<ProblemSummary> list(String userId, Problem.Difficulty difficulty, String topic, String q, Boolean bookmarked, String batchId,
                                             int page, int size) {
        Map<String, ProblemMark> marks = marks(userId);
        List<String> audience = new ArrayList<>(batches.idsOf(userId));
        if (batchId != null) {
            audience.retainAll(List.of(batchId));
        } else {
            audience.add(null);
        }
        Criteria criteria = Criteria.where("status").is(Problem.Status.PUBLISHED).and("batchId").in(audience);
        if (difficulty != null) {
            criteria.and("difficulty").is(difficulty);
        }
        if (topic != null) {
            criteria.and("topics").is(topic);
        }
        if (q != null && !q.isBlank()) {
            String text = q.strip();
            Criteria title = Criteria.where("title").regex(java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(text), java.util.regex.Pattern.CASE_INSENSITIVE));
            // "42" or "#42" also finds problem number 42.
            String digits = text.startsWith("#") ? text.substring(1) : text;
            criteria.andOperator(digits.matches("\\d{1,9}")
                    ? new Criteria().orOperator(title, Criteria.where("number").is(Integer.parseInt(digits)))
                    : title);
        }
        if (bookmarked != null) {
            List<String> ids = marks.values().stream().filter(ProblemMark::isBookmarked).map(ProblemMark::getProblemId).toList();
            if (bookmarked) {
                criteria.and("id").in(ids);
            } else {
                criteria.and("id").nin(ids);
            }
        }
        Set<String> solved = new HashSet<>(solvedIds(userId));
        return PageResponse.find(mongo, Query.query(criteria), Problem.class, page, size, Sort.by("number", "createdAt"))
                .map(p -> {
                    MarkView mark = view(p.getId(), solved.contains(p.getId()), marks.get(p.getId()));
                    return new ProblemSummary(p.getId(), p.getNumber(), p.getTitle(), p.getDifficulty(), p.getTopics(), p.getLeetcodeUrl(),
                            p.getEditorial() != null, p.getBatchId(), mark.solved(), mark.done(), mark.bookmarked(), mark.note());
                });
    }

    public ProblemView get(String userId, String id) {
        Problem p = requireVisible(userId, id);
        MarkView mark = mark(userId, id);
        List<SampleTest> samples = p.visibleTestCases().stream().map(t -> new SampleTest(t.input(), t.expectedOutput())).toList();
        return new ProblemView(p.getId(), p.getNumber(), p.getTitle(), p.getStatement(), p.getDifficulty(), p.getTopics(), p.getInputFormat(),
                p.getOutputFormat(), p.getConstraints(), p.getExamples(), samples, p.getTestCases().size(), p.getStarterCode(), p.getLeetcodeUrl(), p.getEditorial(),
                p.getBatchId(), p.getAuthorName(), p.getStatus(), mark.solved(), mark.done(), mark.bookmarked(), mark.note());
    }

    // ---- bookmark, note, done -------------------------------------------------------------------------

    public MarkView setBookmark(String userId, String id, boolean bookmarked) {
        return setMark(userId, id, "bookmarked", bookmarked);
    }

    public MarkView setDone(String userId, String id, boolean done) {
        return setMark(userId, id, "done", done);
    }

    /** Null removes the note. */
    public MarkView setNote(String userId, String id, String note) {
        return setMark(userId, id, "note", note);
    }

    private MarkView setMark(String userId, String problemId, String field, Object value) {
        requireVisible(userId, problemId);
        Query key = Query.query(Criteria.where("userId").is(userId).and("problemId").is(problemId));
        Update update = new Update().set(field, value);
        try {
            mongo.upsert(key, update, ProblemMark.class);
        } catch (DuplicateKeyException createdInParallel) {
            mongo.updateFirst(key, update, ProblemMark.class);
        }
        return mark(userId, problemId);
    }

    private MarkView mark(String userId, String problemId) {
        ProblemMark mark = mongo.findOne(Query.query(Criteria.where("userId").is(userId).and("problemId").is(problemId)), ProblemMark.class);
        return view(problemId, solvedIds(userId).contains(problemId), mark);
    }

    private static MarkView view(String problemId, boolean solved, ProblemMark mark) {
        return mark == null ? new MarkView(problemId, solved, solved, false, null)
                : new MarkView(problemId, solved, solved || mark.isDone(), mark.isBookmarked(), mark.getNote());
    }

    private Map<String, ProblemMark> marks(String userId) {
        return mongo.find(Query.query(Criteria.where("userId").is(userId)), ProblemMark.class).stream()
                .collect(Collectors.toMap(ProblemMark::getProblemId, Function.identity()));
    }

    // ---- problems added by students -------------------------------------------------------------------

    public Problem add(AuthUser user, Problem problem) {
        if (mongo.count(Query.query(Criteria.where("authorId").is(user.id()).and("status").is(Problem.Status.PENDING_REVIEW)), Problem.class) >= MAX_PENDING_PROBLEMS) {
            throw ApiException.conflict("TOO_MANY_PENDING", "Please wait until your earlier problems have been reviewed");
        }
        problem.setStatus(Problem.Status.PENDING_REVIEW);
        problem.setAuthorId(user.id());
        problem.setAuthorName(user.name());
        problem.setBatchId(null);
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
        incoming.setBatchId(existing.getBatchId());
        incoming.setStatus(Problem.Status.PENDING_REVIEW);
        return mongo.save(incoming);
    }

    public void deleteOwn(String userId, String id) {
        mongo.remove(requireOwnUnpublished(userId, id));
        mongo.remove(Query.query(Criteria.where("problemId").is(id)), ProblemMark.class);
    }

    // ---- attempts -------------------------------------------------------------------------------------

    public ProblemSubmission submit(AuthUser user, String problemId, SubmitRequest request) {
        if (!compiler.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "JUDGE_UNAVAILABLE", "Submissions are not available right now");
        }
        Problem problem = requireVisible(user.id(), problemId);
        if (mongo.exists(Query.query(Criteria.where("userId").is(user.id()).and("status").in(Status.QUEUED, Status.RUNNING)
                .and("attemptId").is(null)), ProblemSubmission.class)) {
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
        query.fields().exclude("code").exclude("failedTest");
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

    /** Batch problems exist for members only. Authors can open and test their own problems before they are published. */
    private Problem requireVisible(String userId, String id) {
        Problem p = mongo.findById(id, Problem.class);
        boolean visible = p != null && (userId.equals(p.getAuthorId())
                || p.getStatus() == Problem.Status.PUBLISHED && (p.getBatchId() == null || batches.isMember(userId, p.getBatchId())));
        if (!visible) {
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
