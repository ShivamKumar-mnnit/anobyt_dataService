package in.anobyt.dataservice.mcqs;

import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.batches.BatchService;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.problems.Problem;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class McqService {

    private static final int MAX_PENDING_MCQS = 50;

    private final MongoTemplate mongo;
    private final BatchService batches;
    private final ActivityService activities;

    /** {@code correctOptions} and {@code explanation} are left out until the user has answered correctly. */
    public record McqView(String id, String question, String imageUrl, Mcq.Type type, List<Mcq.Option> options, Problem.Difficulty difficulty,
                          List<String> topics, String batchId, String authorName, Problem.Status status, boolean solved, int attempts,
                          List<String> yourAnswer, List<String> correctOptions, String explanation) {
    }

    @Schema(name = "McqAnswerRequest")
    public record AnswerRequest(@NotEmpty @Size(max = 10) List<@NotBlank String> options) {
    }

    /** After a wrong answer the correct options stay hidden, so the user can try again. */
    public record AnswerResult(String mcqId, boolean correct, boolean solved, int attempts, List<String> correctOptions, String explanation) {
    }

    /** Questions for everybody and those of the user's batches; with {@code batchId} only those of that batch. */
    public PageResponse<McqView> list(String userId, Problem.Difficulty difficulty, String topic, String q, String batchId, int page, int size) {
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
            criteria.and("question").regex(Pattern.compile(Pattern.quote(q.strip()), Pattern.CASE_INSENSITIVE));
        }
        Map<String, McqAnswer> answers = mongo.find(Query.query(Criteria.where("userId").is(userId)), McqAnswer.class).stream()
                .collect(Collectors.toMap(McqAnswer::getMcqId, Function.identity()));
        return PageResponse.find(mongo, Query.query(criteria), Mcq.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
                .map(m -> view(m, answers.get(m.getId())));
    }

    public McqView get(String userId, String id) {
        return view(requireVisible(userId, id), answerOf(userId, id));
    }

    public AnswerResult answer(String userId, String id, List<String> options) {
        Mcq mcq = requireVisible(userId, id);
        Set<String> chosen = new HashSet<>(options);
        if (!mcq.getOptions().stream().map(Mcq.Option::key).collect(Collectors.toSet()).containsAll(chosen)
                || (mcq.getType() == Mcq.Type.SINGLE_CHOICE && chosen.size() != 1)) {
            throw ApiException.badRequest("INVALID_ANSWER", mcq.getType() == Mcq.Type.SINGLE_CHOICE
                    ? "Choose exactly one of the options" : "Choose from the options of this question");
        }
        boolean correct = chosen.equals(new HashSet<>(mcq.getCorrectOptions()));
        Query key = Query.query(Criteria.where("userId").is(userId).and("mcqId").is(id));
        Update update = new Update().set("options", List.copyOf(chosen)).inc("attempts", 1);
        if (correct) {
            update.set("solved", true);
        }
        try {
            mongo.upsert(key, update, McqAnswer.class);
        } catch (DuplicateKeyException createdInParallel) {
            mongo.updateFirst(key, update, McqAnswer.class);
        }
        if (correct) {
            activities.recordOnce("mcq:" + userId + ":" + id, userId, ActivityType.MCQ_SOLVED, "Solved MCQ: " + shorten(mcq.getQuestion()), id);
        }
        McqAnswer stored = answerOf(userId, id);
        return new AnswerResult(id, correct, stored.isSolved(), stored.getAttempts(),
                correct ? mcq.getCorrectOptions() : null, correct ? mcq.getExplanation() : null);
    }

    // ---- questions added by students ------------------------------------------------------------------

    public Mcq add(AuthUser user, Mcq mcq) {
        mcq.requireValidAnswerKey();
        if (mongo.count(Query.query(Criteria.where("authorId").is(user.id()).and("status").is(Problem.Status.PENDING_REVIEW)), Mcq.class) >= MAX_PENDING_MCQS) {
            throw ApiException.conflict("TOO_MANY_PENDING", "Please wait until your earlier questions have been reviewed");
        }
        mcq.setStatus(Problem.Status.PENDING_REVIEW);
        mcq.setAuthorId(user.id());
        mcq.setAuthorName(user.name());
        mcq.setBatchId(null);
        return mongo.insert(mcq);
    }

    public PageResponse<Mcq> added(String userId, int page, int size) {
        return PageResponse.find(mongo, Query.query(Criteria.where("authorId").is(userId)), Mcq.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    /** Editing sends a rejected question back to review. Published questions can only be changed by administrators. */
    public Mcq updateOwn(String userId, String id, Mcq incoming) {
        Mcq existing = requireOwnUnpublished(userId, id);
        incoming.requireValidAnswerKey();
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
        mongo.remove(Query.query(Criteria.where("mcqId").is(id)), McqAnswer.class);
    }

    private McqAnswer answerOf(String userId, String mcqId) {
        return mongo.findOne(Query.query(Criteria.where("userId").is(userId).and("mcqId").is(mcqId)), McqAnswer.class);
    }

    private static McqView view(Mcq m, McqAnswer answer) {
        boolean solved = answer != null && answer.isSolved();
        return new McqView(m.getId(), m.getQuestion(), m.getImageUrl(), m.getType(), m.getOptions(), m.getDifficulty(), m.getTopics(),
                m.getBatchId(), m.getAuthorName(), m.getStatus(), solved, answer == null ? 0 : answer.getAttempts(),
                answer == null ? null : answer.getOptions(), solved ? m.getCorrectOptions() : null, solved ? m.getExplanation() : null);
    }

    /** Batch questions exist for members only. Authors can open their own questions before they are published. */
    private Mcq requireVisible(String userId, String id) {
        Mcq m = mongo.findById(id, Mcq.class);
        boolean visible = m != null && (userId.equals(m.getAuthorId())
                || m.getStatus() == Problem.Status.PUBLISHED && (m.getBatchId() == null || batches.isMember(userId, m.getBatchId())));
        if (!visible) {
            throw ApiException.notFound("MCQ_NOT_FOUND", "Question not found");
        }
        return m;
    }

    private Mcq requireOwnUnpublished(String userId, String id) {
        Mcq m = mongo.findById(id, Mcq.class);
        if (m == null || !userId.equals(m.getAuthorId())) {
            throw ApiException.notFound("MCQ_NOT_FOUND", "Question not found");
        }
        if (m.getStatus() != Problem.Status.PENDING_REVIEW && m.getStatus() != Problem.Status.REJECTED) {
            throw ApiException.conflict("MCQ_PUBLISHED", "Published questions can only be changed by administrators");
        }
        return m;
    }

    static String shorten(String text) {
        return text.length() <= 80 ? text : text.substring(0, 77) + "...";
    }
}
