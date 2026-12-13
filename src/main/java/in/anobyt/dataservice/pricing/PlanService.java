package in.anobyt.dataservice.pricing;

import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.student.ReferenceDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PlanService {

    private final MongoTemplate mongo;
    private final ReferenceDataService referenceData;

    public List<PlanViews.PlanView> activePlans() {
        return activePlanDocuments().stream().map(PlanViews.PlanView::of).toList();
    }

    /** Accepts the plan id or its code (STARTER, GROWTH, ELITE). */
    public Plan requireActive(String idOrCode) {
        Plan plan = mongo.findOne(Query.query(new Criteria().orOperator(
                Criteria.where("id").is(idOrCode), Criteria.where("code").is(idOrCode))), Plan.class);
        if (plan == null || !plan.isActive()) {
            throw ApiException.notFound("PLAN_NOT_FOUND", "Plan not found");
        }
        return plan;
    }

    public List<PlanViews.FeatureView> features(String idOrCode, String categoryCode) {
        checkCategory(categoryCode);
        Map<String, PlanFeature> resolved = resolve(requireActive(idOrCode).getCode(), categoryCode);
        return definitions().stream()
                .filter(d -> d.appliesTo(categoryCode))
                .map(d -> new PlanViews.FeatureView(d.getKey(), d.nameFor(categoryCode), d.getDescription(), d.getGroup(),
                        PlanViews.FeatureValue.of(resolved.get(d.getKey()))))
                .toList();
    }

    public PlanViews.Comparison compare(String categoryCode) {
        checkCategory(categoryCode);
        List<Plan> plans = activePlanDocuments();
        Map<String, Map<String, PlanFeature>> byPlan = new LinkedHashMap<>();
        plans.forEach(p -> byPlan.put(p.getCode(), resolve(p.getCode(), categoryCode)));

        List<PlanViews.ComparisonRow> rows = new ArrayList<>();
        for (FeatureDefinition d : definitions()) {
            if (!d.appliesTo(categoryCode)) {
                continue;
            }
            Map<String, PlanViews.FeatureValue> values = new LinkedHashMap<>();
            byPlan.forEach((code, features) -> values.put(code, PlanViews.FeatureValue.of(features.get(d.getKey()))));
            rows.add(new PlanViews.ComparisonRow(d.getKey(), d.nameFor(categoryCode), d.getDescription(), d.getGroup(), values));
        }
        return new PlanViews.Comparison(categoryCode, plans.stream().map(PlanViews.PlanView::of).toList(), rows);
    }

    /** The features a student of this category gets with the plan. Snapshotted into the subscription at checkout. */
    public List<PlanFeature> grantedFeatures(String planCode, String categoryCode) {
        Map<String, PlanFeature> resolved = resolve(planCode, categoryCode);
        return definitions().stream()
                .filter(d -> d.appliesTo(categoryCode))
                .map(d -> resolved.get(d.getKey()))
                .filter(f -> f != null && f.isEnabled())
                .toList();
    }

    /** Category-specific rows win over the plan's general rows. */
    private Map<String, PlanFeature> resolve(String planCode, String categoryCode) {
        Map<String, PlanFeature> result = new HashMap<>();
        for (PlanFeature f : mongo.find(Query.query(Criteria.where("planCode").is(planCode)), PlanFeature.class)) {
            boolean general = f.getCategoryCode() == null;
            if (general) {
                result.putIfAbsent(f.getFeatureKey(), f);
            } else if (f.getCategoryCode().equals(categoryCode)) {
                result.put(f.getFeatureKey(), f);
            }
        }
        return result;
    }

    private List<Plan> activePlanDocuments() {
        return mongo.find(Query.query(Criteria.where("active").is(true)).with(Sort.by("tier")), Plan.class);
    }

    private List<FeatureDefinition> definitions() {
        return mongo.find(new Query().with(Sort.by("sortOrder")), FeatureDefinition.class);
    }

    private void checkCategory(String categoryCode) {
        if (categoryCode != null) {
            referenceData.requireCategory(categoryCode);
        }
    }
}
