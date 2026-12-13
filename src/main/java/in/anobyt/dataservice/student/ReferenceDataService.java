package in.anobyt.dataservice.student;

import in.anobyt.dataservice.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/** Student categories and learning tracks. Both are data, so new ones need no code change. */
@Service
@RequiredArgsConstructor
public class ReferenceDataService {

    private final MongoTemplate mongo;

    public List<StudentCategory> activeCategories() {
        return mongo.find(Query.query(Criteria.where("active").is(true)).with(Sort.by("sortOrder")), StudentCategory.class);
    }

    public List<LearningTrack> activeTracks(String categoryCode) {
        Criteria criteria = Criteria.where("active").is(true);
        if (categoryCode != null && !categoryCode.isBlank()) {
            criteria.and("categoryCode").is(categoryCode);
        }
        return mongo.find(Query.query(criteria).with(Sort.by("categoryCode", "sortOrder")), LearningTrack.class);
    }

    public void requireCategory(String code) {
        if (!mongo.exists(Query.query(Criteria.where("code").is(code).and("active").is(true)), StudentCategory.class)) {
            throw ApiException.badRequest("UNKNOWN_CATEGORY", "Unknown student category: " + code);
        }
    }

    public void requireCategories(Collection<String> codes) {
        if (codes != null) {
            codes.forEach(this::requireCategory);
        }
    }

    public void requireTrack(String code, String categoryCode) {
        Criteria criteria = Criteria.where("code").is(code).and("active").is(true).and("categoryCode").is(categoryCode);
        if (!mongo.exists(Query.query(criteria), LearningTrack.class)) {
            throw ApiException.badRequest("UNKNOWN_TRACK", "Learning track " + code + " does not belong to " + categoryCode);
        }
    }
}
