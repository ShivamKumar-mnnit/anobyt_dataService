package in.anobyt.dataservice.pricing;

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

@Tag(name = "Admin - Pricing")
@RestController
@RequestMapping("/api/v1/admin/features")
public class AdminFeatureController extends AdminCrudController<FeatureDefinition> {

    private final ReferenceDataService referenceData;

    public AdminFeatureController(MongoTemplate mongo, ReferenceDataService referenceData) {
        super(mongo, FeatureDefinition.class);
        this.referenceData = referenceData;
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("sortOrder");
    }

    @Override
    protected void validate(FeatureDefinition incoming, FeatureDefinition existing) {
        referenceData.requireCategories(incoming.getCategoryCodes());
    }

    @Override
    protected void carryOver(FeatureDefinition existing, FeatureDefinition incoming) {
        incoming.setKey(existing.getKey());
    }

    @Override
    protected void checkDelete(FeatureDefinition existing) {
        if (mongo.exists(Query.query(Criteria.where("featureKey").is(existing.getKey())), PlanFeature.class)) {
            throw ApiException.conflict("IN_USE", "Remove this feature from all plans first");
        }
    }
}
