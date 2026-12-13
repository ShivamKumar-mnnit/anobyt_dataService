package in.anobyt.dataservice.activity;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Timeline of what a user did. Written by the modules at the moment something happens, never by the frontend. */
@Service
@RequiredArgsConstructor
public class ActivityService {

    private final MongoTemplate mongo;
    private final AppProperties props;

    public record DayCount(String date, long count) {
    }

    public record Streak(int current, int longest, boolean activeToday) {
    }

    public void record(String userId, ActivityType type, String title, String referenceId) {
        recordOnce(null, userId, type, title, referenceId);
    }

    public void recordOnce(String dedupeKey, String userId, ActivityType type, String title, String referenceId) {
        Activity activity = new Activity();
        activity.setUserId(userId);
        activity.setType(type);
        activity.setTitle(title);
        activity.setReferenceId(referenceId);
        activity.setAt(Instant.now());
        activity.setDay(today().toString());
        activity.setLearning(type.isLearning());
        activity.setDedupeKey(dedupeKey);
        try {
            mongo.insert(activity);
        } catch (DuplicateKeyException alreadyRecorded) {
            // The same event was reported twice.
        }
    }

    public PageResponse<Activity> list(String userId, ActivityType type, int page, int size) {
        return list(Query.query(Criteria.where("userId").is(userId)), type, page, size);
    }

    /** {@code query} selects the users. */
    public PageResponse<Activity> list(Query query, ActivityType type, int page, int size) {
        if (type != null) {
            query.addCriteria(Criteria.where("type").is(type));
        }
        return PageResponse.find(mongo, query, Activity.class, page, size, Sort.by(Sort.Direction.DESC, "at", "id"));
    }

    /** Activities per day, for a contribution-style calendar. Days without activity are omitted. */
    public List<DayCount> calendar(String userId, int days) {
        String from = today().minusDays(Math.min(Math.max(days, 1), 366) - 1L).toString();
        return mongo.aggregate(Aggregation.newAggregation(
                        Aggregation.match(Criteria.where("userId").is(userId).and("day").gte(from)),
                        Aggregation.group("day").count().as("count"),
                        Aggregation.project("count").and("_id").as("date"),
                        Aggregation.sort(Sort.by("date"))),
                Activity.class, DayCount.class).getMappedResults();
    }

    /** Consecutive days with at least one learning activity. Today may still be open without breaking the streak. */
    public Streak streak(String userId) {
        List<String> days = mongo.findDistinct(
                Query.query(Criteria.where("userId").is(userId).and("learning").is(true)), "day", Activity.class, String.class);
        return streak(days, today());
    }

    static Streak streak(List<String> days, LocalDate today) {
        Set<LocalDate> active = new TreeSet<>(days.stream().map(LocalDate::parse).toList());
        int longest = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : active) {
            run = previous != null && previous.plusDays(1).equals(day) ? run + 1 : 1;
            longest = Math.max(longest, run);
            previous = day;
        }
        boolean alive = previous != null && !previous.isBefore(today.minusDays(1));
        return new Streak(alive ? run : 0, longest, active.contains(today));
    }

    private LocalDate today() {
        return LocalDate.now(props.zone());
    }
}
