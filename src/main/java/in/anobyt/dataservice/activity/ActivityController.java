package in.anobyt.dataservice.activity;

import org.springframework.data.mongodb.core.query.Query;
import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Activity")
@RestController
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService service;
    private final AdminScope scope;

    @GetMapping("/api/v1/activities/me")
    public PageResponse<Activity> mine(AuthUser user, @RequestParam(required = false) ActivityType type,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return service.list(user.id(), type, page, size);
    }

    @GetMapping("/api/v1/activities/me/calendar")
    public List<ActivityService.DayCount> calendar(AuthUser user, @RequestParam(defaultValue = "365") int days) {
        return service.calendar(user.id(), days);
    }

    @GetMapping("/api/v1/activities/me/streak")
    public ActivityService.Streak streak(AuthUser user) {
        return service.streak(user.id());
    }

    @GetMapping("/api/v1/admin/activities")
    public PageResponse<Activity> all(@RequestParam(required = false) String userId,
                                      @RequestParam(required = false) ActivityType type,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return service.list(scope.limit(new Query(), "userId", userId), type, page, size);
    }
}
