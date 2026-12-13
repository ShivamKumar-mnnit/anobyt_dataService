package in.anobyt.dataservice.learning;

import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@Tag(name = "Admin - Learning")
@RestController
@RequestMapping("/api/v1/admin/courses")
public class AdminCourseController extends AdminCrudController<Course> {

    public AdminCourseController(MongoTemplate mongo) {
        super(mongo, Course.class);
    }

    @Override
    protected Set<String> filters() {
        return Set.of("programId", "status");
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("programId", "sortOrder");
    }

    @Override
    protected void validate(Course incoming, Course existing) {
        if (mongo.findById(incoming.getProgramId(), Program.class) == null) {
            throw ApiException.badRequest("UNKNOWN_PROGRAM", "Unknown program");
        }
    }
}
