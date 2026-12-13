package in.anobyt.dataservice.student;

import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin - Categories and tracks")
@RestController
@RequestMapping("/api/v1/admin/categories")
public class AdminCategoryController extends AdminCrudController<StudentCategory> {

    public AdminCategoryController(MongoTemplate mongo) {
        super(mongo, StudentCategory.class);
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("sortOrder");
    }

    @Override
    protected void carryOver(StudentCategory existing, StudentCategory incoming) {
        incoming.setCode(existing.getCode()); // referenced by profiles and subscriptions
    }

    @Override
    protected void checkDelete(StudentCategory existing) {
        if (mongo.exists(Query.query(Criteria.where("categoryCode").is(existing.getCode())), StudentProfile.class)) {
            throw ApiException.conflict("IN_USE", "Students use this category. Set active=false instead");
        }
    }
}
