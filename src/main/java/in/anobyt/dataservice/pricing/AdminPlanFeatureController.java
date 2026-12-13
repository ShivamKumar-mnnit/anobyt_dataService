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

import java.util.Set;

@Tag(name = "Admin - Pricing")
@RestController
@RequestMapping("/api/v1/admin/plan-features")
public class AdminPlanFeatureController extends AdminCrudController<PlanFeature> {

    private final ReferenceDataService referenceData;

    public AdminPlanFeatureController(MongoTemplate mongo, ReferenceDataService referenceData) {
        super(mongo, PlanFeature.class);
        this.referenceData = referenceData;
    }

    @Override
    protected Set<String> filters() {
        return Set.of("planCode", "featureKey", "categoryCode");
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("planCode", "featureKey");
    }

    @Override
    protected void validate(PlanFeature incoming, PlanFeature existing) {
        if (incoming.getLimit() != null && incoming.getPeriod() == null) {
            throw ApiException.badRequest("PERIOD_REQUIRED", "A usage limit needs a period (WEEKLY, MONTHLY or SUBSCRIPTION)");
        }
        if (incoming.getCategoryCode() != null && incoming.getCategoryCode().isBlank()) {
            incoming.setCategoryCode(null);
        }
        if (incoming.getCategoryCode() != null) {
            referenceData.requireCategory(incoming.getCategoryCode());
        }
        if (!mongo.exists(Query.query(Criteria.where("code").is(incoming.getPlanCode())), Plan.class)) {
            throw ApiException.badRequest("UNKNOWN_PLAN", "Unknown plan: " + incoming.getPlanCode());
        }
        if (!mongo.exists(Query.query(Criteria.where("key").is(incoming.getFeatureKey())), FeatureDefinition.class)) {
            throw ApiException.badRequest("UNKNOWN_FEATURE", "Unknown feature: " + incoming.getFeatureKey());
        }
    }
}
