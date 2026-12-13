package in.anobyt.dataservice.analytics;

import in.anobyt.dataservice.activity.Activity;
import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.batches.BatchService;
import in.anobyt.dataservice.booking.BookingService;
import in.anobyt.dataservice.booking.SlotView;
import in.anobyt.dataservice.doubts.Doubt;
import in.anobyt.dataservice.entitlement.EntitlementService;
import in.anobyt.dataservice.entitlement.EntitlementView;
import in.anobyt.dataservice.interviews.Interview;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.requests.RequestService;
import in.anobyt.dataservice.requests.UserRequest;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.StudentProfile;
import in.anobyt.dataservice.student.StudentService;
import in.anobyt.dataservice.subscription.SubscriptionDtos.CurrentSubscription;
import in.anobyt.dataservice.subscription.SubscriptionService;
import in.anobyt.dataservice.support.SupportSession;
import in.anobyt.dataservice.workshops.WorkshopService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/** Everything the student dashboard shows, in one request. Each section also has its own endpoint for "see all". */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final StudentService students;
    private final SubscriptionService subscriptions;
    private final EntitlementService entitlements;
    private final PerformanceService performance;
    private final ActivityService activities;
    private final BookingService bookings;
    private final WorkshopService workshops;
    private final BatchService batches;
    private final RequestService requests;
    private final NotificationService notifications;
    private final MongoTemplate mongo;

    public record Dashboard(StudentProfile profile, boolean profileComplete, CurrentSubscription subscription,
                            List<EntitlementView> entitlements, PerformanceService.Progress progress, ActivityService.Streak streak,
                            List<Activity> recentActivity, List<SlotView> upcomingInterviews, List<SlotView> upcomingSupportSessions,
                            List<WorkshopService.WorkshopView> upcomingWorkshops, List<BatchService.BatchView> batches,
                            List<UserRequest> recentRequests, long openDoubts, long unreadNotifications) {
    }

    public Dashboard of(AuthUser user) {
        StudentProfile profile = students.getOrCreate(user);
        String id = user.id();
        return new Dashboard(profile, profile.getCategoryCode() != null, subscriptions.current(id), entitlements.list(id),
                performance.progress(id), activities.streak(id), activities.list(id, null, 0, 10).items(),
                bookings.upcoming(id, Interview.class), bookings.upcoming(id, SupportSession.class),
                workshops.mine(id).stream().filter(w -> w.endsAt().isAfter(Instant.now())).limit(5).toList(),
                batches.mine(id), requests.list(id, null, null, null, 0, 5).items(),
                mongo.count(Query.query(Criteria.where("userId").is(id).and("status").ne(Doubt.Status.RESOLVED)), Doubt.class),
                notifications.unreadCount(id));
    }
}
