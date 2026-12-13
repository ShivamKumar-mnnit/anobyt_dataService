package in.anobyt.dataservice.entitlement;

import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.pricing.PlanFeature;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * The only place that decides whether a user may use a premium feature. Business modules call
 * {@link #require} for on/off features and {@link #consume} / {@link #release} for metered ones.
 */
@Service
@RequiredArgsConstructor
public class EntitlementService {

    public static final String NO_SUBSCRIPTION = "NO_ACTIVE_SUBSCRIPTION";
    public static final String NOT_INCLUDED = "FEATURE_NOT_INCLUDED";
    public static final String LIMIT_REACHED = "USAGE_LIMIT_REACHED";

    private final MongoTemplate mongo;
    private final AppProperties props;

    // ---- lifecycle, called by the subscription module -------------------------------------------------

    /** Idempotent: one entitlement per subscription and feature. */
    public void grant(String userId, String subscriptionId, List<PlanFeature> features, Instant startsAt, Instant endsAt) {
        for (PlanFeature f : features) {
            Update update = new Update().set("userId", userId).set("limit", f.getLimit()).set("period", f.getPeriod())
                    .set("level", f.getLevel()).set("startsAt", startsAt).set("endsAt", endsAt).set("active", true)
                    .set("updatedAt", Instant.now()).setOnInsert("createdAt", Instant.now());
            Query key = Query.query(Criteria.where("subscriptionId").is(subscriptionId).and("featureKey").is(f.getFeatureKey()));
            try {
                mongo.upsert(key, update, Entitlement.class);
            } catch (DuplicateKeyException parallelGrant) {
                mongo.updateFirst(key, update, Entitlement.class);
            }
        }
    }

    public void setActive(String subscriptionId, boolean active) {
        mongo.updateMulti(Query.query(Criteria.where("subscriptionId").is(subscriptionId)),
                new Update().set("active", active).set("updatedAt", Instant.now()), Entitlement.class);
    }

    // ---- checks ---------------------------------------------------------------------------------------

    public List<EntitlementView> list(String userId) {
        return mongo.find(Query.query(currentlyValid(userId)).with(Sort.by("featureKey")), Entitlement.class).stream()
                .map(this::view).toList();
    }

    public EntitlementView check(String userId, String featureKey) {
        return find(userId, featureKey).map(this::view)
                .orElseGet(() -> EntitlementView.denied(featureKey, missingReason(userId)));
    }

    public boolean has(String userId, String featureKey) {
        return find(userId, featureKey).isPresent();
    }

    /** For features without metering, or to view something whose use was already counted. */
    public Entitlement require(String userId, String featureKey) {
        return find(userId, featureKey).orElseThrow(() -> denied(missingReason(userId)));
    }

    // ---- usage ----------------------------------------------------------------------------------------

    /**
     * Counts one use, or throws 403 when the feature is not included or its limit is reached. The check and the
     * increment are one atomic update, so parallel requests cannot exceed the limit.
     *
     * @return id to pass to {@link #release} if the use is cancelled later
     */
    public String consume(String userId, String featureKey) {
        Entitlement e = require(userId, featureKey);
        Criteria counter = counter(e);
        if (e.getLimit() != null) {
            counter.and("used").lt(e.getLimit());
        }
        Update update = new Update().inc("used", 1).set("updatedAt", Instant.now())
                .setOnInsert("userId", userId).setOnInsert("featureKey", featureKey);
        EntitlementUsage usage;
        try {
            // With no matching counter this inserts one. If the counter exists but is full, the insert
            // collides with the unique index.
            usage = mongo.findAndModify(Query.query(counter), update,
                    FindAndModifyOptions.options().upsert(true).returnNew(true), EntitlementUsage.class);
        } catch (DuplicateKeyException fullOrParallelInsert) {
            usage = mongo.findAndModify(Query.query(counter), update,
                    FindAndModifyOptions.options().returnNew(true), EntitlementUsage.class);
        }
        if (usage == null) {
            throw denied(LIMIT_REACHED);
        }
        return usage.getId();
    }

    /** Gives one use back, in the period it was taken from. */
    public void release(String usageId) {
        if (usageId != null) {
            mongo.updateFirst(Query.query(Criteria.where("id").is(usageId).and("used").gt(0)),
                    new Update().inc("used", -1).set("updatedAt", Instant.now()), EntitlementUsage.class);
        }
    }

    // ---- helpers --------------------------------------------------------------------------------------

    private Optional<Entitlement> find(String userId, String featureKey) {
        return Optional.ofNullable(mongo.findOne(
                Query.query(currentlyValid(userId).and("featureKey").is(featureKey)).with(Sort.by("startsAt")),
                Entitlement.class));
    }

    /** Dates are checked here as well, so access ends on time even if the expiry job has not run yet. */
    private static Criteria currentlyValid(String userId) {
        Instant now = Instant.now();
        return Criteria.where("userId").is(userId).and("active").is(true)
                .and("startsAt").lte(now).and("endsAt").gt(now);
    }

    private String missingReason(String userId) {
        return mongo.exists(Query.query(currentlyValid(userId)), Entitlement.class) ? NOT_INCLUDED : NO_SUBSCRIPTION;
    }

    private Criteria counter(Entitlement e) {
        return Criteria.where("entitlementId").is(e.getId()).and("periodKey").is(window(e).key());
    }

    private UsagePeriod.Window window(Entitlement e) {
        UsagePeriod period = e.getPeriod() == null ? UsagePeriod.SUBSCRIPTION : e.getPeriod();
        return period.windowAt(Instant.now(), e.getStartsAt(), e.getEndsAt(), props.zone());
    }

    private EntitlementView view(Entitlement e) {
        EntitlementUsage usage = mongo.findOne(Query.query(counter(e)), EntitlementUsage.class);
        int used = usage == null ? 0 : usage.getUsed();
        if (e.getLimit() == null) {
            return new EntitlementView(e.getFeatureKey(), true, null, e.getLevel(), null, used, null, null, null, e.getEndsAt());
        }
        int remaining = Math.max(0, e.getLimit() - used);
        return new EntitlementView(e.getFeatureKey(), remaining > 0, remaining > 0 ? null : LIMIT_REACHED, e.getLevel(),
                e.getLimit(), used, remaining, e.getPeriod(), window(e).endsAt(), e.getEndsAt());
    }

    private static ApiException denied(String reason) {
        return ApiException.forbidden(reason, switch (reason) {
            case NO_SUBSCRIPTION -> "You need an active subscription to use this feature";
            case LIMIT_REACHED -> "You have used this feature as often as your plan allows in the current period";
            default -> "Your plan does not include this feature";
        });
    }
}
