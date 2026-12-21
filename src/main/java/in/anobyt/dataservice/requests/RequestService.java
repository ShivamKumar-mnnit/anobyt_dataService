package in.anobyt.dataservice.requests;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.audit.AuditService;
import in.anobyt.dataservice.batches.Batch;
import in.anobyt.dataservice.batches.BatchService;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.requests.UserRequest.Status;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.ReferenceDataService;
import in.anobyt.dataservice.student.StudentService;
import in.anobyt.dataservice.subscription.Subscription;
import in.anobyt.dataservice.subscription.SubscriptionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import in.anobyt.dataservice.contact.TeamMail;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RequestService {

    private static final int MAX_PENDING = 10;

    private final MongoTemplate mongo;
    private final ReferenceDataService referenceData;
    private final BatchService batches;
    private final ActivityService activities;
    private final NotificationService notifications;
    private final AppProperties props;
    private final SubscriptionService subscriptions;
    private final AuthServiceClient authService;
    private final StudentService students;
    private final AuditService auditService;
    private final TeamMail teamMail;

    /** {@code batch} is required for BATCH_CREATION and ignored otherwise. */
    public record CreateRequest(@NotNull UserRequest.Type type, @NotBlank @Size(max = 150) String title,
                                @Size(max = 4000) String description, @Valid UserRequest.BatchDetails batch) {
    }

    public record Decision(@Size(max = 2000) String response) {
    }

    public UserRequest create(AuthUser user, CreateRequest r) {
        boolean forBatch = r.type() == UserRequest.Type.BATCH_CREATION;
        if (forBatch) {
            if (r.batch() == null) {
                throw ApiException.badRequest("BATCH_DETAILS_REQUIRED", "A batch request needs the batch details");
            }
            referenceData.requireCategory(r.batch().categoryCode());
            if (r.batch().trackCode() != null) {
                referenceData.requireTrack(r.batch().trackCode(), r.batch().categoryCode());
            }
            if (r.batch().endDate() != null && r.batch().endDate().isBefore(r.batch().startDate())) {
                throw ApiException.badRequest("INVALID_DATES", "endDate must not be before startDate");
            }
        }
        if (mongo.count(Query.query(Criteria.where("userId").is(user.id()).and("status").is(Status.PENDING)), UserRequest.class) >= MAX_PENDING) {
            throw ApiException.conflict("TOO_MANY_PENDING", "Please wait until your earlier requests have been answered");
        }
        Optional<Subscription> plan = subscriptions.findCurrent(user.id());
        if (r.type() == UserRequest.Type.ADMIN_ACCESS) {
            checkAdminAccess(user, plan);
        }
        UserRequest request = new UserRequest();
        request.setPlanCode(plan.map(Subscription::getPlanCode).orElse(null));
        request.setUserId(user.id());
        request.setUserName(user.name());
        request.setUserEmail(user.email());
        request.setType(r.type());
        request.setTitle(r.title());
        request.setDescription(r.description());
        request.setBatch(forBatch ? r.batch() : null);
        request.setStatus(Status.PENDING);
        request = mongo.insert(request);
        activities.record(user.id(), ActivityType.REQUEST_SUBMITTED, "Requested: " + request.getTitle(), request.getId());
        Map<String, String> lines = new LinkedHashMap<>();
        lines.put("Type", request.getType().name());
        lines.put("Name", request.getUserName());
        lines.put("E-mail", request.getUserEmail());
        lines.put("Plan", request.getPlanCode());
        lines.put("Request id", request.getId());
        if (request.getBatch() != null) {
            lines.put("Batch", String.valueOf(request.getBatch()));
        }
        teamMail.send("Request: " + request.getTitle(), lines, request.getDescription(), request.getUserEmail(), request.getUserName());
        return request;
    }

    private void checkAdminAccess(AuthUser user, Optional<Subscription> plan) {
        if (user.isAdmin()) {
            throw ApiException.conflict("ALREADY_ADMIN", "You are already an administrator");
        }
        boolean paid = plan.filter(s -> s.getCreditValue() != null && s.getCreditValue().signum() > 0).isPresent();
        if (props.requests().adminAccessNeedsPaidPlan() && !paid) {
            throw ApiException.forbidden("PAID_PLAN_REQUIRED", "You need an active paid plan to ask for administrator access");
        }
        if (mongo.exists(Query.query(Criteria.where("userId").is(user.id()).and("status").is(Status.PENDING)
                .and("type").is(UserRequest.Type.ADMIN_ACCESS)), UserRequest.class)) {
            throw ApiException.conflict("ALREADY_REQUESTED", "Your earlier request is still pending");
        }
    }

    /** {@code scope}: the administrator who asks; null for a user's own requests. */
    public PageResponse<UserRequest> list(String userId, AdminScope scope, Status status, UserRequest.Type type, int page, int size) {
        Query query = new Query();
        if (scope != null) {
            scope.limit(query, "userId", userId);
        } else {
            query.addCriteria(Criteria.where("userId").is(userId));
        }
        if (status != null) {
            query.addCriteria(Criteria.where("status").is(status));
        }
        if (type != null) {
            query.addCriteria(Criteria.where("type").is(type));
        }
        return PageResponse.find(mongo, query, UserRequest.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public UserRequest getOwn(String userId, String id) {
        UserRequest request = require(id);
        if (!request.getUserId().equals(userId)) {
            throw ApiException.notFound("REQUEST_NOT_FOUND", "Request not found");
        }
        return request;
    }

    public UserRequest withdraw(String userId, String id) {
        getOwn(userId, id);
        return decide(id, new Update().set("status", Status.WITHDRAWN));
    }

    /**
     * BATCH_CREATION creates the batch with the requester as its first member. ADMIN_ACCESS makes the user an
     * administrator in the auth service. If that work fails, the request stays pending and can be approved again.
     */
    public UserRequest approve(AuthUser admin, String adminToken, String id, Decision decision) {
        UserRequest request = decide(id, decided(admin, Status.APPROVED, decision));
        try {
            request = carryOut(request, adminToken);
        } catch (RuntimeException e) {
            mongo.updateFirst(Query.query(Criteria.where("id").is(id)), new Update().set("status", Status.PENDING)
                    .unset("decidedBy").unset("decidedAt").unset("response"), UserRequest.class);
            throw e;
        }
        notifyUser(request, "Approved: ");
        return request;
    }

    private UserRequest carryOut(UserRequest request, String adminToken) {
        switch (request.getType()) {
            case BATCH_CREATION -> {
                Batch batch = batches.createFromRequest(toBatch(request), request.getId(), request.getUserId(),
                        request.getUserName(), request.getUserEmail());
                request.setResultId(batch.getId());
                return mongo.save(request);
            }
            case ADMIN_ACCESS -> {
                authService.makeAdmin(request.getUserId(), adminToken);
                students.becameAdmin(request.getUserId());
                auditService.record("ADMIN_ROLE_GRANTED", Map.of("userId", request.getUserId(), "requestId", request.getId()));
                return request;
            }
            default -> {
                return request; // carried out by a person
            }
        }
    }

    public UserRequest reject(AuthUser admin, String id, Decision decision) {
        UserRequest request = decide(id, decided(admin, Status.REJECTED, decision));
        notifyUser(request, "Not approved: ");
        return request;
    }

    private static Update decided(AuthUser admin, Status status, Decision decision) {
        return new Update().set("status", status).set("decidedBy", admin.id()).set("decidedAt", Instant.now())
                .set("response", decision == null ? null : decision.response());
    }

    private UserRequest decide(String id, Update update) {
        UserRequest changed = mongo.findAndModify(Query.query(Criteria.where("id").is(id).and("status").is(Status.PENDING)), update,
                FindAndModifyOptions.options().returnNew(true), UserRequest.class);
        if (changed == null) {
            require(id);
            throw ApiException.conflict("ALREADY_DECIDED", "This request is no longer pending");
        }
        return changed;
    }

    private static Batch toBatch(UserRequest request) {
        UserRequest.BatchDetails d = request.getBatch();
        Batch batch = new Batch();
        batch.setName(d.name());
        batch.setDescription(request.getDescription());
        batch.setCategoryCode(d.categoryCode());
        batch.setTrackCode(d.trackCode());
        batch.setStartDate(d.startDate());
        batch.setEndDate(d.endDate());
        batch.setSchedule(d.schedule());
        batch.setCapacity(d.capacity());
        batch.setAdminEmail(request.getUserEmail()); // manages it once the account is an administrator
        return batch;
    }

    private void notifyUser(UserRequest request, String prefix) {
        notifications.send(request.getUserId(), NotificationType.REQUEST_DECIDED, prefix + request.getTitle(),
                request.getResponse() == null ? "Your request was answered." : request.getResponse(), request.getId());
    }

    private UserRequest require(String id) {
        UserRequest request = mongo.findById(id, UserRequest.class);
        if (request == null) {
            throw ApiException.notFound("REQUEST_NOT_FOUND", "Request not found");
        }
        return request;
    }
}
