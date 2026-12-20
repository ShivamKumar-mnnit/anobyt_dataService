package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mcqs.Mcq;
import in.anobyt.dataservice.problems.Problem;
import in.anobyt.dataservice.student.ReferenceDataService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Tag(name = "Admin - Mock tests")
@RestController
@RequestMapping("/api/v1/admin/tests")
public class AdminTestController extends AdminCrudController<MockTest> {

    private final ReferenceDataService referenceData;
    private final AdminScope scope;

    public AdminTestController(MongoTemplate mongo, ReferenceDataService referenceData, AdminScope scope) {
        super(mongo, MockTest.class);
        this.referenceData = referenceData;
        this.scope = scope;
    }

    /** Tests for everybody and those of the administrator's batches. */
    @Override
    protected Criteria scope() {
        return visibleTo(scope);
    }

    static Criteria visibleTo(AdminScope scope) {
        if (scope.isSuperAdmin()) {
            return null;
        }
        List<String> audience = new ArrayList<>(scope.batchIds());
        audience.add(null);
        return Criteria.where("batchId").in(audience);
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "type", "subject", "exam", "categoryCodes", "batchId");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title");
    }

    @Override
    protected void validate(MockTest incoming, MockTest existing) {
        referenceData.requireCategories(incoming.getCategoryCodes());
        if (incoming.getBatchId() != null) {
            scope.requireBatch(incoming.getBatchId());
        }
        if (existing != null && !Objects.equals(existing.getBatchId(), incoming.getBatchId())) {
            requireQuestionsFitAudience(existing.getId(), incoming.getBatchId());
        }
    }

    /** Otherwise a coding problem or MCQ of one batch would become visible to others through the test. */
    private void requireQuestionsFitAudience(String testId, String batchId) {
        List<TestQuestion> questions = mongo.find(Query.query(Criteria.where("testId").is(testId)), TestQuestion.class);
        List<String> problems = questions.stream().map(TestQuestion::getProblemId).filter(Objects::nonNull).toList();
        List<String> mcqs = questions.stream().map(TestQuestion::getMcqId).filter(Objects::nonNull).toList();
        List<String> audience = new ArrayList<>();
        audience.add(null);
        audience.add(batchId);
        if (mongo.exists(Query.query(Criteria.where("id").in(problems).and("batchId").nin(audience)), Problem.class)
                || mongo.exists(Query.query(Criteria.where("id").in(mcqs).and("batchId").nin(audience)), Mcq.class)) {
            throw ApiException.conflict("QUESTIONS_OF_OTHER_BATCH", "This test has questions that belong to another batch. Remove them first");
        }
    }

    @Override
    protected void checkDelete(MockTest existing) {
        Query byTest = Query.query(Criteria.where("testId").is(existing.getId()));
        if (mongo.exists(byTest, TestAttempt.class)) {
            throw ApiException.conflict("IN_USE", "Students have attempted this test. Set status=ARCHIVED instead");
        }
        mongo.remove(byTest, TestQuestion.class);
    }
}
