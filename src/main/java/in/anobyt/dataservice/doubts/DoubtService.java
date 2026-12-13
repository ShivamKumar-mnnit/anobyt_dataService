package in.anobyt.dataservice.doubts;

import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.entitlement.EntitlementService;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.files.FileService;
import in.anobyt.dataservice.mentors.Mentor;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.pricing.FeatureKeys;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.StudentService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DoubtService {

    private final MongoTemplate mongo;
    private final EntitlementService entitlements;
    private final StudentService students;
    private final MentorService mentors;
    private final FileService files;
    private final NotificationService notifications;
    private final ActivityService activities;

    public record DoubtRequest(@NotBlank @Size(max = 80) String subject, @Size(max = 120) String topic,
                               @NotBlank @Size(max = 200) String title, @NotBlank @Size(max = 8000) String description,
                               @Size(max = 5) List<@NotBlank String> attachments) {
    }

    /** Attachments are ids returned by POST /api/v1/files. */
    public record ReplyRequest(@NotBlank @Size(max = 8000) String text, @Size(max = 5) List<@NotBlank String> attachments) {
    }

    public record ResolveRequest(@Min(1) @Max(5) Integer rating) {
    }

    public Doubt submit(AuthUser user, DoubtRequest request) {
        entitlements.consume(user.id(), FeatureKeys.DOUBT_SOLVING);
        files.requireOwned(request.attachments(), user.id());
        Doubt doubt = new Doubt();
        doubt.setUserId(user.id());
        doubt.setStudentName(user.name());
        doubt.setCategoryCode(students.getOrCreate(user).getCategoryCode());
        doubt.setSubject(request.subject());
        doubt.setTopic(request.topic());
        doubt.setTitle(request.title());
        doubt.setDescription(request.description());
        doubt.setAttachments(request.attachments() == null ? List.of() : request.attachments());
        doubt.setPriority(entitlements.has(user.id(), FeatureKeys.PRIORITY_SUPPORT) ? Doubt.Priority.HIGH : Doubt.Priority.NORMAL);
        doubt.setStatus(Doubt.Status.OPEN);
        doubt = mongo.insert(doubt);
        activities.record(user.id(), ActivityType.DOUBT_SUBMITTED, "Asked: " + doubt.getTitle(), doubt.getId());
        return doubt;
    }

    public PageResponse<Doubt> mine(String userId, Doubt.Status status, int page, int size) {
        Criteria criteria = Criteria.where("userId").is(userId);
        if (status != null) {
            criteria.and("status").is(status);
        }
        return PageResponse.find(mongo, Query.query(criteria), Doubt.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public Doubt get(String userId, String id) {
        Doubt doubt = mongo.findById(id, Doubt.class);
        if (doubt == null || !doubt.getUserId().equals(userId)) {
            throw notFound();
        }
        return doubt;
    }

    public Doubt replyByStudent(AuthUser user, String id, ReplyRequest request) {
        Doubt doubt = get(user.id(), id);
        if (doubt.getStatus() == Doubt.Status.RESOLVED) {
            throw ApiException.conflict("DOUBT_RESOLVED", "This doubt is resolved. Please submit a new one");
        }
        addReply(doubt, user, user.name(), false, request);
        doubt.setStatus(doubt.getMentorId() == null ? Doubt.Status.OPEN : Doubt.Status.ASSIGNED);
        return mongo.save(doubt);
    }

    public Doubt resolve(String userId, String id, ResolveRequest request) {
        Doubt doubt = get(userId, id);
        doubt.setStatus(Doubt.Status.RESOLVED);
        doubt.setResolvedAt(Instant.now());
        doubt.setRating(request == null ? null : request.rating());
        return mongo.save(doubt);
    }

    /** Doubts of this mentor plus open ones nobody has taken. HIGH priority first, then oldest first. */
    public PageResponse<Doubt> forMentor(AuthUser user, Doubt.Status status, int page, int size) {
        Query query = Query.query(new Criteria().orOperator(Criteria.where("mentorId").is(mentors.require(user).getId()),
                Criteria.where("mentorId").is(null).and("status").is(Doubt.Status.OPEN)));
        if (status != null) {
            query.addCriteria(Criteria.where("status").is(status));
        }
        // "HIGH" sorts before "NORMAL".
        return PageResponse.find(mongo, query, Doubt.class, page, size, Sort.by("priority", "createdAt"));
    }

    /** The first mentor who answers an unassigned doubt takes it over. */
    public Doubt replyByMentor(AuthUser user, String id, ReplyRequest request) {
        Mentor mentor = mentors.require(user);
        Doubt doubt = mongo.findById(id, Doubt.class);
        if (doubt == null || (doubt.getMentorId() != null && !doubt.getMentorId().equals(mentor.getId()))) {
            throw notFound();
        }
        if (doubt.getStatus() == Doubt.Status.RESOLVED) {
            throw ApiException.conflict("DOUBT_RESOLVED", "This doubt is already resolved");
        }
        doubt.setMentorId(mentor.getId());
        doubt.setMentorName(mentor.getName());
        addReply(doubt, user, mentor.getName(), true, request);
        doubt.setStatus(Doubt.Status.ANSWERED);
        doubt = mongo.save(doubt);
        notifications.send(doubt.getUserId(), NotificationType.MENTOR_REPLY, "Answer to: " + doubt.getTitle(),
                mentor.getName() + " answered your doubt.", id);
        return doubt;
    }

    public PageResponse<Doubt> all(Doubt.Status status, int page, int size) {
        Query query = status == null ? new Query() : Query.query(Criteria.where("status").is(status));
        return PageResponse.find(mongo, query, Doubt.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public Doubt assign(String id, String mentorId) {
        Mentor mentor = mentors.requireActive(mentorId);
        Doubt doubt = mongo.findById(id, Doubt.class);
        if (doubt == null) {
            throw notFound();
        }
        doubt.setMentorId(mentor.getId());
        doubt.setMentorName(mentor.getName());
        if (doubt.getStatus() == Doubt.Status.OPEN) {
            doubt.setStatus(Doubt.Status.ASSIGNED);
        }
        doubt = mongo.save(doubt);
        if (mentor.getUserId() != null) {
            notifications.send(mentor.getUserId(), NotificationType.DOUBT_ASSIGNED, "New doubt: " + doubt.getTitle(),
                    "A doubt from " + doubt.getStudentName() + " was assigned to you.", id);
        }
        return doubt;
    }

    private void addReply(Doubt doubt, AuthUser author, String name, boolean fromMentor, ReplyRequest request) {
        files.requireOwned(request.attachments(), author.id());
        doubt.getReplies().add(new Doubt.Reply(author.id(), name, fromMentor, request.text(),
                request.attachments() == null ? List.of() : request.attachments(), Instant.now()));
    }

    private static ApiException notFound() {
        return ApiException.notFound("DOUBT_NOT_FOUND", "Doubt not found");
    }
}
