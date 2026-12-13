package in.anobyt.dataservice.government;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.government.GovernmentView.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Public lists of government jobs and results. */
@Service
@RequiredArgsConstructor
public class GovernmentService {

    static final Duration LATEST = Duration.ofHours(72);
    static final Sort NEWEST = Sort.by(Sort.Order.desc("sortDate"), Sort.Order.desc("id"));
    private static final int MAX_LATEST = 100;

    private final MongoTemplate mongo;
    private final AppProperties props;

    public record Filter(String q, String organization, String examCategory, String state, String qualification,
                         String jobType, ApplicationStatus applicationStatus, LocalDate publishedFrom,
                         LocalDate publishedTo) {
    }

    public PageResponse<GovernmentView> jobs(Filter filter, int page, int size) {
        List<Criteria> all = common(filter);
        contains(all, "qualification", filter.qualification());
        contains(all, "jobType", filter.jobType());
        if (filter.applicationStatus() != null) {
            all.add(applicationStatus(filter.applicationStatus(), LocalDate.now(props.zone())));
        }
        return PageResponse.find(mongo, query(all), GovernmentJob.class, page, size, NEWEST).map(this::view);
    }

    public PageResponse<GovernmentView> results(Filter filter, int page, int size) {
        return PageResponse.find(mongo, query(common(filter)), GovernmentResult.class, page, size, NEWEST)
                .map(GovernmentView::of);
    }

    public List<GovernmentView> latestJobs() {
        return latest(GovernmentJob.class).stream().map(this::view).toList();
    }

    public List<GovernmentView> latestResults() {
        return latest(GovernmentResult.class).stream().map(GovernmentView::of).toList();
    }

    /** Jobs and results published in the last 72 hours, newest first. */
    public List<GovernmentView> latestUpdates() {
        return Stream.concat(latestJobs().stream(), latestResults().stream())
                .sorted(Comparator.comparing(GovernmentView::publishedAt).reversed()).limit(MAX_LATEST).toList();
    }

    public GovernmentView job(String id) {
        return view(require(GovernmentJob.class, id, "Job"));
    }

    public GovernmentView result(String id) {
        return GovernmentView.of(require(GovernmentResult.class, id, "Result"));
    }

    public String applicationUrl(String jobId) {
        return destination(require(GovernmentJob.class, jobId, "Job").getApplicationUrl());
    }

    public String resultUrl(String resultId) {
        return destination(require(GovernmentResult.class, resultId, "Result").getOfficialResultUrl());
    }

    private static String destination(String url) {
        if (url == null || !OfficialUrls.isTrusted(url)) {
            throw ApiException.notFound("LINK_NOT_AVAILABLE", "The source gives no official link for this record");
        }
        return url;
    }

    private GovernmentView view(GovernmentJob job) {
        return GovernmentView.of(job, props.zone());
    }

    private <T extends GovernmentRecord> List<T> latest(Class<T> type) {
        Query query = Query.query(Criteria.where("status").is(GovernmentRecord.Status.ACTIVE)
                .and("publishedAt").gte(Instant.now().minus(LATEST)));
        return mongo.find(query.with(Sort.by(Sort.Direction.DESC, "publishedAt")).limit(MAX_LATEST), type);
    }

    private <T extends GovernmentRecord> T require(Class<T> type, String id, String name) {
        T found = mongo.findById(id, type);
        if (found == null || found.getStatus() != GovernmentRecord.Status.ACTIVE) {
            throw ApiException.notFound("NOT_FOUND", name + " not found");
        }
        return found;
    }

    private List<Criteria> common(Filter filter) {
        List<Criteria> all = new ArrayList<>();
        all.add(Criteria.where("status").is(GovernmentRecord.Status.ACTIVE));
        if (filter.q() != null && !filter.q().isBlank()) {
            Pattern text = text(filter.q());
            all.add(new Criteria().orOperator(Criteria.where("title").regex(text),
                    Criteria.where("organization").regex(text), Criteria.where("examinationName").regex(text)));
        }
        contains(all, "organization", filter.organization());
        contains(all, "examCategory", filter.examCategory());
        contains(all, "state", filter.state());
        if (filter.publishedFrom() != null) {
            all.add(Criteria.where("publishedAt").gte(filter.publishedFrom().atStartOfDay(props.zone()).toInstant()));
        }
        if (filter.publishedTo() != null) {
            all.add(Criteria.where("publishedAt")
                    .lt(filter.publishedTo().plusDays(1).atStartOfDay(props.zone()).toInstant()));
        }
        return all;
    }

    private static Criteria applicationStatus(ApplicationStatus status, LocalDate today) {
        Criteria notUpcoming = new Criteria().orOperator(Criteria.where("applicationStartDate").is(null),
                Criteria.where("applicationStartDate").lte(today));
        return switch (status) {
            case CLOSED -> Criteria.where("applicationLastDate").lt(today);
            case OPEN -> new Criteria().andOperator(Criteria.where("applicationLastDate").gte(today), notUpcoming);
            case UNKNOWN -> new Criteria().andOperator(Criteria.where("applicationLastDate").is(null), notUpcoming);
            case UPCOMING -> new Criteria().andOperator(Criteria.where("applicationStartDate").gt(today),
                    new Criteria().orOperator(Criteria.where("applicationLastDate").is(null),
                            Criteria.where("applicationLastDate").gte(today)));
        };
    }

    private static void contains(List<Criteria> all, String field, String value) {
        if (value != null && !value.isBlank()) {
            all.add(Criteria.where(field).regex(text(value)));
        }
    }

    private static Pattern text(String value) {
        return Pattern.compile(Pattern.quote(value.strip()), Pattern.CASE_INSENSITIVE);
    }

    private static Query query(List<Criteria> all) {
        return Query.query(new Criteria().andOperator(all));
    }
}
