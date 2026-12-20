package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.common.ChoiceRules;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mcqs.Mcq;
import in.anobyt.dataservice.problems.Problem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Admin - Mock tests")
@RestController
@RequestMapping("/api/v1/admin/tests/{testId}/questions")
@RequiredArgsConstructor
public class AdminQuestionController {

    /** Every coding answer is judged on one small shared machine. */
    private static final int MAX_CODING_QUESTIONS = 10;

    private final MongoTemplate mongo;
    private final AdminScope scope;

    public record QuestionsRequest(@NotEmpty @Size(max = 300) List<@Valid TestQuestion> questions) {
    }

    @GetMapping
    public List<TestQuestion> list(@PathVariable String testId) {
        requireTest(testId);
        return mongo.find(Query.query(Criteria.where("testId").is(testId)).with(Sort.by("sortOrder", "id")), TestQuestion.class);
    }

    @Operation(summary = "Add one or many questions. MCQs, numeric and coding questions can be mixed",
            description = "From the question bank: {\"mcqId\": \"...\"} or {\"problemId\": \"...\"} with marks is enough. MCQs are copied, coding problems are linked.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<TestQuestion> add(@PathVariable String testId, @Valid @RequestBody QuestionsRequest request) {
        MockTest test = requireTest(testId);
        request.questions().forEach(q -> {
            prepare(test, q);
            q.setTestId(testId);
        });
        requireCodingLimit(testId, null, request.questions().stream().filter(q -> q.getType() == TestQuestion.Type.CODING).count());
        return List.copyOf(mongo.insertAll(request.questions()));
    }

    @PutMapping("/{id}")
    public TestQuestion update(@PathVariable String testId, @PathVariable String id, @Valid @RequestBody TestQuestion question) {
        MockTest test = requireTest(testId);
        TestQuestion existing = require(testId, id);
        prepare(test, question);
        requireCodingLimit(testId, id, question.getType() == TestQuestion.Type.CODING ? 1 : 0);
        question.setId(existing.getId());
        question.setVersion(existing.getVersion());
        question.setCreatedAt(existing.getCreatedAt());
        question.setTestId(testId);
        return mongo.save(question);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String testId, @PathVariable String id) {
        requireTest(testId);
        mongo.remove(require(testId, id));
    }

    private TestQuestion require(String testId, String id) {
        TestQuestion q = mongo.findOne(Query.query(Criteria.where("id").is(id).and("testId").is(testId)), TestQuestion.class);
        if (q == null) {
            throw ApiException.notFound("NOT_FOUND", "Question not found");
        }
        return q;
    }

    private MockTest requireTest(String testId) {
        Criteria visible = AdminTestController.visibleTo(scope);
        Criteria id = Criteria.where("id").is(testId);
        MockTest test = mongo.findOne(Query.query(visible == null ? id : new Criteria().andOperator(id, visible)), MockTest.class);
        if (test == null) {
            throw ApiException.notFound("NOT_FOUND", "MockTest not found");
        }
        return test;
    }

    private void requireCodingLimit(String testId, String replacedId, long added) {
        if (added > 0 && added + mongo.count(Query.query(Criteria.where("testId").is(testId).and("type").is(TestQuestion.Type.CODING)
                .and("id").ne(replacedId)), TestQuestion.class) > MAX_CODING_QUESTIONS) {
            throw ApiException.badRequest("TOO_MANY_CODING_QUESTIONS", "A test can have " + MAX_CODING_QUESTIONS + " coding questions at most");
        }
    }

    /** Fills in what comes from the question bank and checks the question. */
    private void prepare(MockTest test, TestQuestion q) {
        if (q.getProblemId() != null && q.getMcqId() != null) {
            throw ApiException.badRequest("INVALID_QUESTION", "Send either mcqId or problemId, not both");
        }
        if (q.getProblemId() != null) {
            Problem problem = mongo.findById(q.getProblemId(), Problem.class);
            requireUsable(test, problem != null, problem == null ? null : problem.getStatus(), problem == null ? null : problem.getBatchId(), "Coding problem");
            q.setType(TestQuestion.Type.CODING);
            q.setText(blank(q.getText()) ? problem.getTitle() : q.getText());
            q.setTopic(q.getTopic() == null ? first(problem.getTopics()) : q.getTopic());
            q.setOptions(List.of());
            q.setCorrectOptions(List.of());
            q.setCorrectNumber(null);
            return;
        }
        if (q.getType() == TestQuestion.Type.CODING) {
            throw ApiException.badRequest("INVALID_QUESTION", "Coding questions need the problemId of a coding problem");
        }
        // With a text, this is an edited copy: the changes must not be overwritten.
        if (q.getMcqId() != null && blank(q.getText())) {
            Mcq mcq = mongo.findById(q.getMcqId(), Mcq.class);
            requireUsable(test, mcq != null, mcq == null ? null : mcq.getStatus(), mcq == null ? null : mcq.getBatchId(), "MCQ");
            q.setType(TestQuestion.Type.valueOf(mcq.getType().name()));
            q.setText(mcq.getQuestion());
            q.setImageUrl(mcq.getImageUrl());
            q.setOptions(mcq.getOptions().stream().map(o -> new TestQuestion.Option(o.key(), o.text())).toList());
            q.setCorrectOptions(mcq.getCorrectOptions());
            q.setExplanation(q.getExplanation() == null ? mcq.getExplanation() : q.getExplanation());
            q.setTopic(q.getTopic() == null ? first(mcq.getTopics()) : q.getTopic());
        }
        validate(q);
    }

    /** ARCHIVED is allowed: such questions cannot be practised before the test. */
    private static void requireUsable(MockTest test, boolean exists, Problem.Status status, String batchId, String what) {
        if (!exists || (status != Problem.Status.PUBLISHED && status != Problem.Status.ARCHIVED)
                || (batchId != null && !batchId.equals(test.getBatchId()))) {
            throw ApiException.badRequest("QUESTION_NOT_USABLE", what + " not found, not approved yet, or it belongs to a batch this test is not for");
        }
    }

    private static boolean blank(String text) {
        return text == null || text.isBlank();
    }

    private static String first(List<String> topics) {
        return topics.isEmpty() ? null : topics.get(0);
    }

    private static void validate(TestQuestion q) {
        if (blank(q.getText())) {
            throw ApiException.badRequest("INVALID_QUESTION", "Every question needs a text, an mcqId or a problemId");
        }
        if (q.getType() == TestQuestion.Type.NUMERIC) {
            if (q.getCorrectNumber() == null) {
                throw ApiException.badRequest("INVALID_QUESTION", "Numeric questions need correctNumber: " + q.getText());
            }
            return;
        }
        ChoiceRules.check(q.getOptions().stream().map(TestQuestion.Option::key).toList(), q.getCorrectOptions(),
                q.getType() == TestQuestion.Type.SINGLE_CHOICE, q.getText());
    }
}
