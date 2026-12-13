package in.anobyt.dataservice.analytics;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.booking.BookableSlot;
import in.anobyt.dataservice.career.CareerReview;
import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.doubts.Doubt;
import in.anobyt.dataservice.interviews.Interview;
import in.anobyt.dataservice.payment.PaymentOrder;
import in.anobyt.dataservice.problems.Problem;
import in.anobyt.dataservice.projects.ProjectAssignment;
import in.anobyt.dataservice.requests.UserRequest;
import in.anobyt.dataservice.student.StudentProfile;
import in.anobyt.dataservice.subscription.Subscription;
import in.anobyt.dataservice.support.SupportSession;
import in.anobyt.dataservice.tests.TestResult;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.DateOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Tag(name = "Admin - Analytics")
@RestController
@RequestMapping("/api/v1/admin/analytics")
@RequiredArgsConstructor
public class AdminAnalyticsController {

    private final MongoTemplate mongo;
    private final AppProperties props;
    private final AdminScope scope;

    public record Count(String key, long count) {
    }

    public record MonthlyRevenue(String month, BigDecimal revenue, long orders) {
    }

    public record Overview(long students, long newStudentsLast30Days, List<Count> studentsByCategory, long activeSubscriptions,
                           List<Count> activeSubscriptionsByPlan, long testsTakenLast30Days, long upcomingInterviews,
                           long upcomingSupportSessions, Pending pending) {
    }

    /** Work waiting for staff. */
    public record Pending(long requests, long problems, long doubts, long projectReviews, long careerReviews) {
    }

    /** Numbers of an ADMIN cover the students in their batches. */
    @GetMapping("/overview")
    public Overview overview() {
        Instant now = Instant.now();
        Instant monthAgo = now.minus(Duration.ofDays(30));
        Criteria active = of("userId").and("status").is(Subscription.Status.ACTIVE).and("startsAt").lte(now).and("endsAt").gt(now);
        Criteria booked = of("studentId").and("status").is(BookableSlot.Status.BOOKED).and("startsAt").gt(now);
        return new Overview(mongo.count(Query.query(StudentProfile.notStaff(of("userId"))), StudentProfile.class),
                mongo.count(Query.query(StudentProfile.notStaff(of("userId")).and("createdAt").gte(monthAgo)), StudentProfile.class),
                countBy(StudentProfile.notStaff(of("userId")), "categoryCode", StudentProfile.class),
                mongo.count(Query.query(active), Subscription.class),
                countBy(active, "planCode", Subscription.class),
                mongo.count(Query.query(of("userId").and("createdAt").gte(monthAgo)), TestResult.class),
                mongo.count(Query.query(booked), Interview.class),
                mongo.count(Query.query(booked), SupportSession.class),
                new Pending(countStatus(UserRequest.Status.PENDING, UserRequest.class),
                        mongo.count(Query.query(of("authorId").and("status").is(Problem.Status.PENDING_REVIEW)), Problem.class),
                        mongo.count(Query.query(of("userId").and("status").in(Doubt.Status.OPEN, Doubt.Status.ASSIGNED)), Doubt.class),
                        countStatus(ProjectAssignment.Status.SUBMITTED, ProjectAssignment.class),
                        countStatus(CareerReview.Status.REQUESTED, CareerReview.class)));
    }

    /** Paid and not refunded orders per month of payment. */
    @GetMapping("/revenue")
    public List<MonthlyRevenue> revenue(@RequestParam(defaultValue = "12") int months) {
        Instant from = Instant.now().atZone(props.zone()).minusMonths(Math.min(Math.max(months, 1), 60) - 1L)
                .withDayOfMonth(1).toLocalDate().atStartOfDay(props.zone()).toInstant();
        return mongo.aggregate(Aggregation.newAggregation(
                Aggregation.match(of("userId").and("status").is(PaymentOrder.Status.PAID).and("paidAt").gte(from)),
                Aggregation.project("amount").and(DateOperators.dateOf("paidAt")
                        .withTimezone(DateOperators.Timezone.valueOf(props.zone().getId())).toString("%Y-%m")).as("month"),
                Aggregation.group("month").sum("amount").as("revenue").count().as("orders"),
                Aggregation.project("revenue", "orders").and("_id").as("month"),
                Aggregation.sort(Sort.by("month"))), PaymentOrder.class, MonthlyRevenue.class).getMappedResults();
    }

    private long countStatus(Enum<?> status, Class<?> type) {
        return mongo.count(Query.query(of("userId").and("status").is(status)), type);
    }

    /** Every document has the field; super administrators count all of them. */
    private Criteria of(String field) {
        return scope.isSuperAdmin() ? Criteria.where(field).exists(true) : Criteria.where(field).in(scope.studentIds());
    }

    private List<Count> countBy(Criteria criteria, String field, Class<?> type) {
        return mongo.aggregate(Aggregation.newAggregation(Aggregation.match(criteria), Aggregation.group(field).count().as("count"),
                Aggregation.project("count").and("_id").as("key"), Aggregation.sort(Sort.by("key"))), type, Count.class).getMappedResults();
    }
}
