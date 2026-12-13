package in.anobyt.dataservice.learning;

import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.common.Categories;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.common.PublishStatus;
import in.anobyt.dataservice.entitlement.EntitlementService;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.pricing.FeatureKeys;
import in.anobyt.dataservice.student.StudentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LearningService {

    private final MongoTemplate mongo;
    private final EntitlementService entitlements;
    private final ActivityService activities;
    private final NotificationService notifications;
    private final StudentService studentService;

    /** {@code locked}: premium resource without access, so url and content are left out. */
    public record ResourceView(String id, String title, String description, LearningResource.Type type, String subject,
                               String topic, String courseId, boolean premium, boolean locked, boolean completed,
                               String url, String content) {
    }

    public record StudyPlanRequest(@NotBlank @Size(max = 150) String title, @Size(max = 2000) String description,
                                   @NotEmpty @Size(max = 100) List<@Valid TaskRequest> tasks) {
    }

    public record TaskRequest(@NotBlank @Size(max = 300) String title, LocalDate dueDate) {
    }

    public List<Program> programs(String category) {
        return mongo.find(Query.query(publishedFor(category)).with(Sort.by("sortOrder")), Program.class);
    }

    public List<Course> courses(String programId) {
        return mongo.find(Query.query(Criteria.where("status").is(PublishStatus.PUBLISHED).and("programId").is(programId))
                .with(Sort.by("sortOrder")), Course.class);
    }

    public PageResponse<ResourceView> resources(String userId, String category, String courseId, String subject, int page, int size) {
        Criteria criteria = publishedFor(category);
        if (courseId != null) {
            criteria.and("courseId").is(courseId);
        }
        if (subject != null) {
            criteria.and("subject").is(subject);
        }
        boolean entitled = entitlements.has(userId, FeatureKeys.LEARNING_RESOURCES);
        Set<String> completed = new HashSet<>(mongo.findDistinct(Query.query(Criteria.where("userId").is(userId)),
                "resourceId", ResourceProgress.class, String.class));
        return PageResponse.find(mongo, Query.query(criteria), LearningResource.class, page, size, Sort.by("sortOrder", "title"))
                .map(r -> view(r, entitled, completed.contains(r.getId())));
    }

    public ResourceView resource(String userId, String id) {
        LearningResource r = requireResource(id);
        if (r.isPremium()) {
            entitlements.require(userId, FeatureKeys.LEARNING_RESOURCES);
        }
        boolean completed = mongo.exists(Query.query(Criteria.where("userId").is(userId).and("resourceId").is(id)), ResourceProgress.class);
        return view(r, true, completed);
    }

    public void complete(String userId, String id) {
        LearningResource r = requireResource(id);
        if (r.isPremium()) {
            entitlements.require(userId, FeatureKeys.LEARNING_RESOURCES);
        }
        ResourceProgress progress = new ResourceProgress();
        progress.setUserId(userId);
        progress.setResourceId(id);
        try {
            mongo.insert(progress);
            activities.record(userId, ActivityType.RESOURCE_COMPLETED, "Completed " + r.getTitle(), id);
        } catch (DuplicateKeyException alreadyCompleted) {
            // Completing twice is fine.
        }
    }

    private LearningResource requireResource(String id) {
        LearningResource r = mongo.findById(id, LearningResource.class);
        if (r == null || r.getStatus() != PublishStatus.PUBLISHED) {
            throw ApiException.notFound("RESOURCE_NOT_FOUND", "Learning resource not found");
        }
        return r;
    }

    private static ResourceView view(LearningResource r, boolean entitled, boolean completed) {
        boolean locked = r.isPremium() && !entitled;
        return new ResourceView(r.getId(), r.getTitle(), r.getDescription(), r.getType(), r.getSubject(), r.getTopic(),
                r.getCourseId(), r.isPremium(), locked, completed, locked ? null : r.getUrl(), locked ? null : r.getContent());
    }

    private static Criteria publishedFor(String category) {
        Criteria criteria = Criteria.where("status").is(PublishStatus.PUBLISHED);
        return category == null ? criteria : criteria.and("categoryCodes").in(Categories.orEveryone(category));
    }

    // ---- study plans ----------------------------------------------------------------------------------

    public List<StudyPlan> studyPlans(String userId) {
        return mongo.find(Query.query(Criteria.where("userId").is(userId)).with(Sort.by(Sort.Direction.DESC, "createdAt")), StudyPlan.class);
    }

    public StudyPlan createOwnPlan(String userId, StudyPlanRequest request) {
        if (mongo.count(Query.query(Criteria.where("userId").is(userId)), StudyPlan.class) >= 100) {
            throw ApiException.conflict("TOO_MANY_PLANS", "Delete an old plan before creating a new one");
        }
        return insertPlan(userId, userId, false, request);
    }

    public StudyPlan assignPlan(String staffId, String studentId, StudyPlanRequest request) {
        studentService.require(studentId);
        StudyPlan plan = insertPlan(studentId, staffId, true, request);
        notifications.send(studentId, NotificationType.STUDY_PLAN_ASSIGNED, "New study plan: " + plan.getTitle(),
                "Your mentor prepared a study plan for you.", plan.getId());
        return plan;
    }

    private StudyPlan insertPlan(String userId, String createdBy, boolean assigned, StudyPlanRequest request) {
        StudyPlan plan = new StudyPlan();
        plan.setUserId(userId);
        plan.setCreatedBy(createdBy);
        plan.setAssigned(assigned);
        plan.setTitle(request.title());
        plan.setDescription(request.description());
        plan.setTasks(new ArrayList<>(request.tasks().stream()
                .map(t -> new StudyPlan.Task(UUID.randomUUID().toString(), t.title(), t.dueDate(), false, null)).toList()));
        return mongo.insert(plan);
    }

    public StudyPlan setTaskCompleted(String userId, String planId, String taskId, boolean completed) {
        StudyPlan plan = requirePlan(userId, planId);
        StudyPlan.Task task = plan.getTasks().stream().filter(t -> t.getId().equals(taskId)).findFirst()
                .orElseThrow(() -> ApiException.notFound("TASK_NOT_FOUND", "Task not found"));
        task.setCompleted(completed);
        task.setCompletedAt(completed ? Instant.now() : null);
        StudyPlan saved = mongo.save(plan);
        if (completed) {
            activities.recordOnce("task:" + taskId, userId, ActivityType.STUDY_TASK_COMPLETED, "Completed task: " + task.getTitle(), planId);
        }
        return saved;
    }

    public void deletePlan(String userId, String planId) {
        StudyPlan plan = requirePlan(userId, planId);
        if (plan.isAssigned()) {
            throw ApiException.forbidden("PLAN_ASSIGNED", "Plans assigned by a mentor cannot be deleted");
        }
        mongo.remove(plan);
    }

    private StudyPlan requirePlan(String userId, String planId) {
        StudyPlan plan = mongo.findOne(Query.query(Criteria.where("id").is(planId).and("userId").is(userId)), StudyPlan.class);
        if (plan == null) {
            throw ApiException.notFound("PLAN_NOT_FOUND", "Study plan not found");
        }
        return plan;
    }
}
