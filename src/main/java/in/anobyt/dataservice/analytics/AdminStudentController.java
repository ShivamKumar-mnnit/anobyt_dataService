package in.anobyt.dataservice.analytics;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.activity.Activity;
import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.entitlement.EntitlementService;
import in.anobyt.dataservice.entitlement.EntitlementView;
import in.anobyt.dataservice.student.ProfileUpdateRequest;
import in.anobyt.dataservice.student.StudentProfile;
import in.anobyt.dataservice.student.StudentService;
import in.anobyt.dataservice.subscription.SubscriptionDtos.CurrentSubscription;
import in.anobyt.dataservice.subscription.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.regex.Pattern;

@Tag(name = "Admin - Students")
@RestController
@RequestMapping("/api/v1/admin/students")
@RequiredArgsConstructor
public class AdminStudentController {

    private final MongoTemplate mongo;
    private final StudentService students;
    private final SubscriptionService subscriptions;
    private final EntitlementService entitlements;
    private final PerformanceService performance;
    private final ActivityService activities;
    private final AdminScope scope;

    public record StudentOverview(StudentProfile profile, CurrentSubscription subscription, List<EntitlementView> entitlements,
                                  PerformanceService.Progress progress, PerformanceService.Performance performance,
                                  ActivityService.Streak streak, List<Activity> recentActivity) {
    }

    @Operation(summary = "role=USER: students. role=ADMIN: administrators and super administrators. Without role: both")
    @GetMapping
    public PageResponse<StudentProfile> list(@RequestParam(required = false) String q, @RequestParam(required = false) String categoryCode,
                                             @RequestParam(required = false) StudentProfile.Role role,
                                             @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        Query query = scope.limit(new Query(), "userId", null);
        if (q != null && !q.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(q.strip()), Pattern.CASE_INSENSITIVE);
            query.addCriteria(new Criteria().orOperator(Criteria.where("name").regex(pattern), Criteria.where("email").regex(pattern)));
        }
        if (categoryCode != null) {
            query.addCriteria(Criteria.where("categoryCode").is(categoryCode));
        }
        if (role == StudentProfile.Role.USER) {
            query.addCriteria(Criteria.where("role").nin(StudentProfile.Role.ADMIN, StudentProfile.Role.SUPER_ADMIN));
        } else if (role == StudentProfile.Role.ADMIN) {
            query.addCriteria(Criteria.where("role").in(StudentProfile.Role.ADMIN, StudentProfile.Role.SUPER_ADMIN));
        } else if (role != null) {
            query.addCriteria(Criteria.where("role").is(role));
        }
        return PageResponse.find(mongo, query, StudentProfile.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @GetMapping("/{userId}")
    public StudentOverview get(@PathVariable String userId) {
        scope.requireStudent(userId);
        return new StudentOverview(students.require(userId), subscriptions.current(userId), entitlements.list(userId),
                performance.progress(userId), performance.performance(userId), activities.streak(userId),
                activities.list(userId, null, 0, 20).items());
    }

    @PutMapping("/{userId}")
    public StudentProfile update(@PathVariable String userId, @Valid @RequestBody ProfileUpdateRequest request) {
        scope.requireStudent(userId);
        return students.updateByAdmin(userId, request);
    }
}
