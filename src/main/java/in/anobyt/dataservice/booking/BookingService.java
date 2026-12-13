package in.anobyt.dataservice.booking;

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
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.StudentService;
import in.anobyt.dataservice.subscription.SubscriptionService;
import lombok.RequiredArgsConstructor;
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

/** Booking rules shared by interviews and one-to-one support sessions. */
@Service
@RequiredArgsConstructor
public class BookingService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a");

    private final MongoTemplate mongo;
    private final EntitlementService entitlements;
    private final SubscriptionService subscriptions;
    private final StudentService students;
    private final MentorService mentors;
    private final NotificationService notifications;
    private final ActivityService activities;
    private final AppProperties props;

    public <T extends BookableSlot> PageResponse<SlotView> available(AuthUser user, Class<T> type, int page, int size) {
        String category = students.getOrCreate(user).getCategoryCode();
        Criteria criteria = Criteria.where("status").is(BookableSlot.Status.AVAILABLE).and("startsAt").gt(Instant.now());
        if (category != null) {
            criteria.and("categoryCodes").in(Categories.orEveryone(category));
        }
        return PageResponse.find(mongo, Query.query(criteria), type, page, size, Sort.by("startsAt")).map(s -> view(s, user.id()));
    }

    public <T extends BookableSlot> PageResponse<SlotView> mine(String userId, Class<T> type, int page, int size) {
        return PageResponse.find(mongo, Query.query(Criteria.where("studentId").is(userId)), type, page, size,
                Sort.by(Sort.Direction.DESC, "startsAt")).map(s -> view(s, userId));
    }

    public <T extends BookableSlot> List<SlotView> upcoming(String userId, Class<T> type) {
        return mongo.find(Query.query(Criteria.where("studentId").is(userId).and("status").is(BookableSlot.Status.BOOKED)
                        .and("startsAt").gt(Instant.now().minus(Duration.ofHours(1)))).with(Sort.by("startsAt")).limit(10), type)
                .stream().map(s -> view(s, userId)).toList();
    }

    /** Counts one use of the feature and takes the slot. If another student was faster, the use is given back. */
    public <T extends BookableSlot> SlotView book(AuthUser user, Class<T> type, String featureKey, ActivityType activity,
                                                  BookingRequest request) {
        T slot = require(type, request.slotId());
        Instant now = Instant.now();
        if (slot.getStatus() != BookableSlot.Status.AVAILABLE || !slot.getStartsAt().isAfter(now)) {
            throw slotTaken();
        }
        String category = students.getOrCreate(user).getCategoryCode();
        if (slot.getCategoryCodes() != null && !slot.getCategoryCodes().isEmpty() && !slot.getCategoryCodes().contains(category)) {
            throw ApiException.forbidden("CATEGORY_MISMATCH", "This session is offered to another student category");
        }
        entitlements.require(user.id(), featureKey);
        if (subscriptions.paidUntil(user.id()).filter(end -> slot.getStartsAt().isBefore(end)).isEmpty()) {
            throw ApiException.forbidden("AFTER_SUBSCRIPTION_END", "This session takes place after your subscription ends");
        }
        String usageId = entitlements.consume(user.id(), featureKey);
        T booked = mongo.findAndModify(Query.query(Criteria.where("id").is(slot.getId()).and("status").is(BookableSlot.Status.AVAILABLE)),
                new Update().set("status", BookableSlot.Status.BOOKED).set("studentId", user.id()).set("studentName", user.name())
                        .set("studentNote", request.note()).set("bookedAt", now).set("usageId", usageId),
                FindAndModifyOptions.options().returnNew(true), type);
        if (booked == null) {
            entitlements.release(usageId);
            throw slotTaken();
        }
        notifications.send(user.id(), NotificationType.SESSION_BOOKED, "Booked: " + booked.getTitle(),
                "Your session is on " + time(booked.getStartsAt()) + ".", booked.getId());
        activities.record(user.id(), activity, "Booked " + booked.getTitle(), booked.getId());
        return view(booked, user.id());
    }

    public <T extends BookableSlot> void cancelByStudent(String userId, Class<T> type, String id) {
        T slot = require(type, id);
        if (!userId.equals(slot.getStudentId())) {
            throw ApiException.notFound("SESSION_NOT_FOUND", "Session not found");
        }
        if (Instant.now().isAfter(slot.getStartsAt().minus(props.booking().cancellationNotice()))) {
            throw ApiException.conflict("TOO_LATE_TO_CANCEL", "Sessions can be cancelled until "
                    + props.booking().cancellationNotice().toHours() + " hours before they start");
        }
        T cancelled = mongo.findAndModify(Query.query(Criteria.where("id").is(id).and("status").is(BookableSlot.Status.BOOKED)
                        .and("studentId").is(userId)),
                new Update().set("status", BookableSlot.Status.AVAILABLE).unset("studentId").unset("studentName")
                        .unset("studentNote").unset("bookedAt").unset("usageId"), type); // returns the document before the change
        if (cancelled == null) {
            throw ApiException.conflict("INVALID_STATUS", "This session can no longer be cancelled");
        }
        entitlements.release(cancelled.getUsageId());
    }

    /** The mentor or an administrator calls the session off. The student gets the use back. */
    public <T extends BookableSlot> T cancelByStaff(Class<T> type, String id) {
        T before = mongo.findAndModify(Query.query(Criteria.where("id").is(id)
                        .and("status").in(BookableSlot.Status.AVAILABLE, BookableSlot.Status.BOOKED)),
                new Update().set("status", BookableSlot.Status.CANCELLED), type);
        if (before == null) {
            require(type, id);
            throw ApiException.conflict("INVALID_STATUS", "Only available or booked sessions can be cancelled");
        }
        if (before.getStatus() == BookableSlot.Status.BOOKED) {
            entitlements.release(before.getUsageId());
            notifications.send(before.getStudentId(), NotificationType.SESSION_CANCELLED, "Cancelled: " + before.getTitle(),
                    "Your session on " + time(before.getStartsAt()) + " was cancelled. You can book another one.", id);
        }
        return require(type, id);
    }

    public <T extends BookableSlot> PageResponse<T> forMentor(AuthUser user, Class<T> type, BookableSlot.Status status, int page, int size) {
        Criteria criteria = Criteria.where("mentorId").is(mentors.require(user).getId());
        if (status != null) {
            criteria.and("status").is(status);
        }
        return PageResponse.find(mongo, Query.query(criteria), type, page, size, Sort.by(Sort.Direction.DESC, "startsAt"));
    }

    public <T extends BookableSlot> T requireForMentor(AuthUser user, Class<T> type, String id) {
        T slot = require(type, id);
        if (!mentors.require(user).getId().equals(slot.getMentorId())) {
            throw ApiException.notFound("SESSION_NOT_FOUND", "Session not found");
        }
        return slot;
    }

    public <T extends BookableSlot> T close(Class<T> type, String id, BookableSlot.Status to, Update extra) {
        T closed = mongo.findAndModify(Query.query(Criteria.where("id").is(id).and("status").is(BookableSlot.Status.BOOKED)),
                extra.set("status", to), FindAndModifyOptions.options().returnNew(true), type);
        if (closed == null) {
            throw ApiException.conflict("INVALID_STATUS", "Only booked sessions can be closed");
        }
        return closed;
    }

    public <T extends BookableSlot> void sendReminders(Class<T> type) {
        Instant now = Instant.now();
        for (T slot : mongo.find(Query.query(Criteria.where("status").is(BookableSlot.Status.BOOKED)
                .and("startsAt").gt(now).lte(now.plus(Duration.ofHours(24)))), type)) {
            notifications.sendOnce("session:" + slot.getId() + ":" + slot.getStudentId(), slot.getStudentId(),
                    NotificationType.SESSION_REMINDER, "Reminder: " + slot.getTitle(),
                    "Your session starts on " + time(slot.getStartsAt()) + ".", slot.getId());
        }
    }

    public <T extends BookableSlot> T require(Class<T> type, String id) {
        T slot = mongo.findById(id, type);
        if (slot == null) {
            throw ApiException.notFound("SESSION_NOT_FOUND", "Session not found");
        }
        return slot;
    }

    private SlotView view(BookableSlot s, String userId) {
        boolean own = userId.equals(s.getStudentId());
        return new SlotView(s.getId(), s.getKind(), s.getTitle(), s.getDescription(), s.getMentorId(), mentors.nameOf(s.getMentorId()),
                s.getStartsAt(), s.endsAt(), s.getDurationMinutes(), s.getCategoryCodes(), s.getStatus(),
                own ? s.getMeetingUrl() : null, own ? s.getStudentNote() : null);
    }

    private String time(Instant instant) {
        return TIME.format(instant.atZone(props.zone()));
    }

    private static ApiException slotTaken() {
        return ApiException.conflict("SLOT_NOT_AVAILABLE", "This slot is no longer available");
    }
}
