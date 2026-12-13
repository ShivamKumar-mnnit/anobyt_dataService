package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.exception.ApiException;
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

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Tag(name = "Admin - Mock tests")
@RestController
@RequestMapping("/api/v1/admin/tests/{testId}/questions")
@RequiredArgsConstructor
public class AdminQuestionController {

    private final MongoTemplate mongo;

    public record QuestionsRequest(@NotEmpty @Size(max = 300) List<@Valid TestQuestion> questions) {
    }

    @GetMapping
    public List<TestQuestion> list(@PathVariable String testId) {
        return mongo.find(Query.query(Criteria.where("testId").is(testId)).with(Sort.by("sortOrder", "id")), TestQuestion.class);
    }

    @Operation(summary = "Add one or many questions")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<TestQuestion> add(@PathVariable String testId, @Valid @RequestBody QuestionsRequest request) {
        if (mongo.findById(testId, MockTest.class) == null) {
            throw ApiException.notFound("NOT_FOUND", "MockTest not found");
        }
        request.questions().forEach(q -> {
            validate(q);
            q.setTestId(testId);
        });
        return List.copyOf(mongo.insertAll(request.questions()));
    }

    @PutMapping("/{id}")
    public TestQuestion update(@PathVariable String testId, @PathVariable String id, @Valid @RequestBody TestQuestion question) {
        TestQuestion existing = require(testId, id);
        validate(question);
        question.setId(existing.getId());
        question.setVersion(existing.getVersion());
        question.setCreatedAt(existing.getCreatedAt());
        question.setTestId(testId);
        return mongo.save(question);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String testId, @PathVariable String id) {
        mongo.remove(require(testId, id));
    }

    private TestQuestion require(String testId, String id) {
        TestQuestion q = mongo.findOne(Query.query(Criteria.where("id").is(id).and("testId").is(testId)), TestQuestion.class);
        if (q == null) {
            throw ApiException.notFound("NOT_FOUND", "Question not found");
        }
        return q;
    }

    /** A question without a valid answer key would silently mark every student wrong. */
    private static void validate(TestQuestion q) {
        if (q.getType() == TestQuestion.Type.NUMERIC) {
            if (q.getCorrectNumber() == null) {
                throw ApiException.badRequest("INVALID_QUESTION", "Numeric questions need correctNumber: " + q.getText());
            }
            return;
        }
        Set<String> keys = q.getOptions().stream().map(TestQuestion.Option::key).collect(Collectors.toCollection(HashSet::new));
        if (q.getOptions().size() < 2 || keys.size() != q.getOptions().size()) {
            throw ApiException.badRequest("INVALID_QUESTION", "Choice questions need at least two options with different keys: " + q.getText());
        }
        boolean single = q.getType() == TestQuestion.Type.SINGLE_CHOICE;
        if (q.getCorrectOptions().isEmpty() || !keys.containsAll(q.getCorrectOptions()) || (single && q.getCorrectOptions().size() != 1)) {
            throw ApiException.badRequest("INVALID_QUESTION", "correctOptions must name " + (single ? "exactly one" : "existing") + " option: " + q.getText());
        }
    }
}
