package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.student.ReferenceDataService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@Tag(name = "Admin - Mock tests")
@RestController
@RequestMapping("/api/v1/admin/tests")
public class AdminTestController extends AdminCrudController<MockTest> {

    private final ReferenceDataService referenceData;

    public AdminTestController(MongoTemplate mongo, ReferenceDataService referenceData) {
        super(mongo, MockTest.class);
        this.referenceData = referenceData;
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "type", "subject", "exam", "categoryCodes");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title");
    }

    @Override
    protected void validate(MockTest incoming, MockTest existing) {
        referenceData.requireCategories(incoming.getCategoryCodes());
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
