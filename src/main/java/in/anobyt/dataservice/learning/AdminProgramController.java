package in.anobyt.dataservice.learning;

import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.student.ReferenceDataService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@Tag(name = "Admin - Learning")
@RestController
@RequestMapping("/api/v1/admin/programs")
public class AdminProgramController extends AdminCrudController<Program> {

    private final ReferenceDataService referenceData;

    public AdminProgramController(MongoTemplate mongo, ReferenceDataService referenceData) {
        super(mongo, Program.class);
        this.referenceData = referenceData;
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "categoryCodes");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title");
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("sortOrder");
    }

    @Override
    protected void validate(Program incoming, Program existing) {
        referenceData.requireCategories(incoming.getCategoryCodes());
    }

    @Override
    protected void checkDelete(Program existing) {
        if (mongo.exists(Query.query(Criteria.where("programId").is(existing.getId())), Course.class)) {
            throw ApiException.conflict("IN_USE", "Delete the courses of this program first");
        }
    }
}
