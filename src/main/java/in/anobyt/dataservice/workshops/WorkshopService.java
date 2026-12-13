package in.anobyt.dataservice.workshops;

import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.common.Categories;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.entitlement.EntitlementService;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.pricing.FeatureKeys;
import in.anobyt.dataservice.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class WorkshopService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a");

    private final MongoTemplate mongo;
    private final EntitlementService entitlements;
    private final MentorService mentors;
    private final NotificationService notifications;
    private final ActivityService activities;
    private final AppProperties props;

    public record WorkshopView(String id, String title, String description, String topic, String speaker,
                               List<String> categoryCodes, Instant startsAt, Instant endsAt, int durationMinutes,
                               Integer capacity, Integer seatsLeft, Workshop.Access access, Workshop.Status status,
                               boolean registered, String meetingUrl, String recordingUrl, List<Workshop.Material> materials) {
    }

    /** Upcoming workshops, or past ones (for recordings). */
    public PageResponse<WorkshopView> list(String userId, String category, boolean past, int page, int size) {
        Instant now = Instant.now();
        Criteria criteria = past
                ? Criteria.where("status").in(Workshop.Status.PUBLISHED, Workshop.Status.COMPLETED).and("startsAt").lt(now)
                : Criteria.where("status").is(Workshop.Status.PUBLISHED).and("startsAt").gte(now);
        if (category != null) {
            criteria.and("categoryCodes").in(Categories.orEveryone(category));
        }
        return PageResponse.find(mongo, Query.query(criteria), Workshop.class, page, size,
                Sort.by(past ? Sort.Direction.DESC : Sort.Direction.ASC, "startsAt")).map(w -> view(w, isRegistered(userId, w.getId())));
    }

    public WorkshopView get(String userId, String id) {
        Workshop workshop = mongo.findById(id, Workshop.class);
        if (workshop == null || workshop.getStatus() == Workshop.Status.DRAFT) {
            throw notFound();
        }
        return view(workshop, isRegistered(userId, id));
    }

    public WorkshopView register(AuthUser user, String id) {
        Workshop workshop = mongo.findById(id, Workshop.class);
        if (workshop == null || workshop.getStatus() == Workshop.Status.DRAFT) {
            throw notFound();
        }
        if (workshop.getStatus() != Workshop.Status.PUBLISHED || !Instant.now().isBefore(workshop.endsAt())) {
            throw ApiException.conflict("REGISTRATION_CLOSED", "Registration for this workshop is closed");
        }
        if (isRegistered(user.id(), id)) {
            throw alreadyRegistered();
        }
        String usageId = switch (workshop.getAccess()) {
            case FREE -> null;
            case STANDARD -> entitlements.consume(user.id(), FeatureKeys.WORKSHOPS);
            case ADVANCED -> entitlements.consume(user.id(), FeatureKeys.ADVANCED_WORKSHOPS);
        };
        // The seat is taken with a conditional update, so the capacity cannot be exceeded by parallel requests.
        Criteria free = Criteria.where("id").is(id).and("status").is(Workshop.Status.PUBLISHED);
        if (workshop.getCapacity() != null) {
            free.and("registeredCount").lt(workshop.getCapacity());
        }
        Workshop seated = mongo.findAndModify(Query.query(free), new Update().inc("registeredCount", 1),
                FindAndModifyOptions.options().returnNew(true), Workshop.class);
        if (seated == null) {
            entitlements.release(usageId);
            throw ApiException.conflict("WORKSHOP_FULL", "All seats of this workshop are taken");
        }
        WorkshopRegistration registration = new WorkshopRegistration();
        registration.setWorkshopId(id);
        registration.setUserId(user.id());
        registration.setStudentName(user.name());
        registration.setStudentEmail(user.email());
        registration.setUsageId(usageId);
        try {
            mongo.insert(registration);
        } catch (DuplicateKeyException registeredInParallel) {
            entitlements.release(usageId);
            giveSeatBack(id);
            throw alreadyRegistered();
        }
        notifications.send(user.id(), NotificationType.WORKSHOP_REGISTERED, "Registered: " + workshop.getTitle(),
                "The workshop is on " + time(workshop.getStartsAt()) + ".", id);
        activities.record(user.id(), ActivityType.WORKSHOP_REGISTERED, "Registered for " + workshop.getTitle(), id);
        return view(seated, true);
    }

    public void unregister(String userId, String id) {
        Workshop workshop = mongo.findById(id, Workshop.class);
        if (workshop == null) {
            throw notFound();
        }
        if (Instant.now().isAfter(workshop.getStartsAt().minus(props.booking().cancellationNotice()))) {
            throw ApiException.conflict("TOO_LATE_TO_CANCEL", "Registrations can be cancelled until "
                    + props.booking().cancellationNotice().toHours() + " hours before the start");
        }
        WorkshopRegistration removed = mongo.findAndRemove(Query.query(Criteria.where("workshopId").is(id).and("userId").is(userId)), WorkshopRegistration.class);
        if (removed == null) {
            throw ApiException.notFound("NOT_REGISTERED", "You are not registered for this workshop");
        }
        entitlements.release(removed.getUsageId());
        giveSeatBack(id);
    }

    public List<WorkshopView> mine(String userId) {
        return mongo.find(Query.query(Criteria.where("userId").is(userId)).with(Sort.by(Sort.Direction.DESC, "createdAt")).limit(100), WorkshopRegistration.class)
                .stream().map(r -> mongo.findById(r.getWorkshopId(), Workshop.class)).filter(Objects::nonNull).map(w -> view(w, true)).toList();
    }

    /** Called after an administrator set the status to CANCELLED. */
    public void refundRegistrations(Workshop workshop) {
        for (WorkshopRegistration r : mongo.find(Query.query(Criteria.where("workshopId").is(workshop.getId()).and("usageId").ne(null)), WorkshopRegistration.class)) {
            WorkshopRegistration claimed = mongo.findAndModify(Query.query(Criteria.where("id").is(r.getId()).and("usageId").ne(null)),
                    new Update().unset("usageId"), WorkshopRegistration.class);
            if (claimed != null) {
                entitlements.release(claimed.getUsageId());
            }
        }
        for (WorkshopRegistration r : mongo.find(Query.query(Criteria.where("workshopId").is(workshop.getId())), WorkshopRegistration.class)) {
            notifications.sendOnce("workshop-cancelled:" + r.getId(), r.getUserId(), NotificationType.SESSION_CANCELLED,
                    "Cancelled: " + workshop.getTitle(), "The workshop on " + time(workshop.getStartsAt()) + " was cancelled.", workshop.getId());
        }
    }

    public void sendReminders() {
        Instant now = Instant.now();
        for (Workshop w : mongo.find(Query.query(Criteria.where("status").is(Workshop.Status.PUBLISHED)
                .and("startsAt").gt(now).lte(now.plus(Duration.ofHours(24)))), Workshop.class)) {
            for (WorkshopRegistration r : mongo.find(Query.query(Criteria.where("workshopId").is(w.getId())), WorkshopRegistration.class)) {
                notifications.sendOnce("workshop:" + r.getId(), r.getUserId(), NotificationType.WORKSHOP_REMINDER,
                        "Reminder: " + w.getTitle(), "The workshop starts on " + time(w.getStartsAt()) + ".", w.getId());
            }
        }
    }

    private void giveSeatBack(String id) {
        mongo.updateFirst(Query.query(Criteria.where("id").is(id).and("registeredCount").gt(0)), new Update().inc("registeredCount", -1), Workshop.class);
    }

    private boolean isRegistered(String userId, String workshopId) {
        return mongo.exists(Query.query(Criteria.where("workshopId").is(workshopId).and("userId").is(userId)), WorkshopRegistration.class);
    }

    private WorkshopView view(Workshop w, boolean registered) {
        String speaker = w.getSpeaker() != null ? w.getSpeaker() : mentors.nameOf(w.getMentorId());
        Integer seatsLeft = w.getCapacity() == null ? null : Math.max(0, w.getCapacity() - w.getRegisteredCount());
        return new WorkshopView(w.getId(), w.getTitle(), w.getDescription(), w.getTopic(), speaker, w.getCategoryCodes(), w.getStartsAt(),
                w.endsAt(), w.getDurationMinutes(), w.getCapacity(), seatsLeft, w.getAccess(), w.getStatus(), registered,
                registered ? w.getMeetingUrl() : null, registered ? w.getRecordingUrl() : null, registered ? w.getMaterials() : null);
    }

    private String time(Instant instant) {
        return TIME.format(instant.atZone(props.zone()));
    }

    private static ApiException notFound() {
        return ApiException.notFound("WORKSHOP_NOT_FOUND", "Workshop not found");
    }

    private static ApiException alreadyRegistered() {
        return ApiException.conflict("ALREADY_REGISTERED", "You are already registered for this workshop");
    }
}
