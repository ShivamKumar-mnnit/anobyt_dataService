package in.anobyt.dataservice.learning;

import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.student.ReferenceDataService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@Tag(name = "Admin - Learning")
@RestController
@RequestMapping("/api/v1/admin/resources")
public class AdminResourceController extends AdminCrudController<LearningResource> {

    private final ReferenceDataService referenceData;

    public AdminResourceController(MongoTemplate mongo, ReferenceDataService referenceData) {
        super(mongo, LearningResource.class);
        this.referenceData = referenceData;
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "courseId", "subject", "type", "premium", "categoryCodes");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title", "topic");
    }

    @Override
    protected void validate(LearningResource incoming, LearningResource existing) {
        referenceData.requireCategories(incoming.getCategoryCodes());
        if (incoming.getCourseId() != null && mongo.findById(incoming.getCourseId(), Course.class) == null) {
            throw ApiException.badRequest("UNKNOWN_COURSE", "Unknown course");
        }
    }
}
