package in.anobyt.dataservice.student;

import in.anobyt.dataservice.common.AdminCrudController;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@Tag(name = "Admin - Categories and tracks")
@RestController
@RequestMapping("/api/v1/admin/learning-tracks")
public class AdminTrackController extends AdminCrudController<LearningTrack> {

    private final ReferenceDataService referenceData;

    public AdminTrackController(MongoTemplate mongo, ReferenceDataService referenceData) {
        super(mongo, LearningTrack.class);
        this.referenceData = referenceData;
    }

    @Override
    protected Set<String> filters() {
        return Set.of("categoryCode", "active");
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("categoryCode", "sortOrder");
    }

    @Override
    protected void validate(LearningTrack incoming, LearningTrack existing) {
        referenceData.requireCategory(incoming.getCategoryCode());
    }

    @Override
    protected void carryOver(LearningTrack existing, LearningTrack incoming) {
        incoming.setCode(existing.getCode());
    }
}
