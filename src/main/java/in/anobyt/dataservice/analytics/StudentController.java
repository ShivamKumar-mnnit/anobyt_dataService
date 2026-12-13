package in.anobyt.dataservice.analytics;

import in.anobyt.dataservice.entitlement.EntitlementService;
import in.anobyt.dataservice.pricing.FeatureKeys;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.ProfileUpdateRequest;
import in.anobyt.dataservice.student.StudentProfile;
import in.anobyt.dataservice.student.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Student")
@RestController
@RequestMapping("/api/v1/students/me")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService students;
    private final DashboardService dashboard;
    private final PerformanceService performance;
    private final EntitlementService entitlements;

    @Operation(summary = "Own profile. Created automatically on first use")
    @GetMapping
    public StudentProfile me(AuthUser user) {
        return students.getOrCreate(user);
    }

    @PutMapping
    public StudentProfile update(AuthUser user, @Valid @RequestBody ProfileUpdateRequest request) {
        return students.update(user, request);
    }

    @GetMapping("/dashboard")
    public DashboardService.Dashboard dashboard(AuthUser user) {
        return dashboard.of(user);
    }

    @GetMapping("/progress")
    public PerformanceService.Progress progress(AuthUser user) {
        return performance.progress(user.id());
    }

    @Operation(summary = "Subject and topic analysis, weak topics and trend. Needs PERFORMANCE_ANALYTICS")
    @GetMapping("/performance")
    public PerformanceService.Performance performance(AuthUser user) {
        entitlements.require(user.id(), FeatureKeys.PERFORMANCE_ANALYTICS);
        return performance.performance(user.id());
    }
}
