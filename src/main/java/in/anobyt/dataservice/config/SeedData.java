package in.anobyt.dataservice.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.anobyt.dataservice.content.WebsiteContent;
import in.anobyt.dataservice.entitlement.UsagePeriod;
import in.anobyt.dataservice.pricing.FeatureDefinition;
import in.anobyt.dataservice.pricing.Plan;
import in.anobyt.dataservice.pricing.PlanFeature;
import in.anobyt.dataservice.student.LearningTrack;
import in.anobyt.dataservice.student.StudentCategory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Fills empty collections with the categories, plans and comparison matrix from the product specification.
 * A collection that already has data is never touched, so changes made by administrators are safe.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeedData implements ApplicationRunner {

    private final MongoTemplate mongo;
    private final ObjectMapper objectMapper;

    private record FeatureValue(String feature, Map<String, Value> plans) {
    }

    private record Value(Boolean enabled, Integer limit, UsagePeriod period, String level, String display) {
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        // Not an annotation: subscriptions embed PlanFeature, and Spring Data would index the embedded copies as well.
        mongo.indexOps(PlanFeature.class).createIndex(new Index().on("planCode", Sort.Direction.ASC)
                .on("featureKey", Sort.Direction.ASC).on("categoryCode", Sort.Direction.ASC).unique());

        seed(StudentCategory.class, read("categories", new TypeReference<>() { }));
        seed(LearningTrack.class, read("learning-tracks", new TypeReference<>() { }));
        seed(Plan.class, read("plans", new TypeReference<>() { }));
        seed(FeatureDefinition.class, read("features", new TypeReference<>() { }));
        seed(PlanFeature.class, planFeatures(read("plan-features", new TypeReference<>() { })));
        seed(WebsiteContent.class, read("content", new TypeReference<>() { }));
    }

    private <T> void seed(Class<T> type, List<T> documents) {
        if (mongo.count(new Query().limit(1), type) == 0) {
            mongo.insertAll(documents);
            log.info("Seeded {} {} documents", documents.size(), type.getSimpleName());
        }
    }

    private static List<PlanFeature> planFeatures(List<FeatureValue> rows) {
        List<PlanFeature> result = new ArrayList<>();
        for (FeatureValue row : rows) {
            row.plans().forEach((plan, v) -> {
                PlanFeature f = new PlanFeature();
                f.setPlanCode(plan);
                f.setFeatureKey(row.feature());
                f.setEnabled(v.enabled() == null || v.enabled());
                f.setLimit(v.limit());
                f.setPeriod(v.period());
                f.setLevel(v.level());
                f.setDisplayValue(v.display());
                result.add(f);
            });
        }
        return result;
    }

    private <T> List<T> read(String name, TypeReference<List<T>> type) throws IOException {
        try (InputStream in = new ClassPathResource("seed/" + name + ".json").getInputStream()) {
            return objectMapper.readValue(in, type);
        }
    }
}
