package in.anobyt.dataservice.projects;

import io.swagger.v3.oas.annotations.media.Schema;
import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.common.Categories;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.common.PublishStatus;
import in.anobyt.dataservice.entitlement.EntitlementService;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.files.FileService;
import in.anobyt.dataservice.mentors.Mentor;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.pricing.FeatureKeys;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.StudentProfile;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final MongoTemplate mongo;
    private final EntitlementService entitlements;
    private final FileService files;
    private final MentorService mentors;
    private final ActivityService activities;
    private final NotificationService notifications;

    /** {@code materials} are only filled in for enrolled students. */
    public record ProjectView(String id, String title, String summary, String description, Project.Difficulty difficulty,
                              List<String> categoryCodes, List<String> techStack, List<String> requirements,
                              List<Project.Milestone> milestones, boolean premium, boolean enrolled,
                              List<Project.Material> materials) {
    }

    @Schema(name = "ProjectSubmitRequest")
    public record SubmitRequest(@NotBlank @StudentProfile.Url String repositoryUrl, @StudentProfile.Url String deployedUrl,
                                @Size(max = 4000) String notes, @Size(max = 10) List<@NotBlank String> attachments) {
    }

    @Schema(name = "ProjectReviewRequest")
    public record ReviewRequest(@NotNull ProjectReview.Decision decision, @Min(1) @Max(5) Integer rating,
                                @NotBlank @Size(max = 8000) String feedback, @Size(max = 30) List<@NotBlank String> improvements) {
    }

    public record AssignmentDetails(ProjectAssignment assignment, ProjectView project, List<ProjectSubmission> submissions,
                                    List<ProjectReview> reviews) {
    }

    public PageResponse<ProjectView> list(String userId, String category, Project.Difficulty difficulty, int page, int size) {
        Criteria criteria = Criteria.where("status").is(PublishStatus.PUBLISHED);
        if (category != null) {
            criteria.and("categoryCodes").in(Categories.orEveryone(category));
        }
        if (difficulty != null) {
            criteria.and("difficulty").is(difficulty);
        }
        return PageResponse.find(mongo, Query.query(criteria), Project.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
                .map(p -> view(p, findAssignment(userId, p.getId()) != null));
    }

    public ProjectView get(String userId, String id) {
        return view(requirePublished(id), findAssignment(userId, id) != null);
    }

    public ProjectAssignment enroll(AuthUser user, String projectId) {
        Project project = requirePublished(projectId);
        if (findAssignment(user.id(), projectId) != null) {
            throw alreadyEnrolled();
        }
        String usageId = project.isPremium() ? entitlements.consume(user.id(), FeatureKeys.INDUSTRY_PROJECTS) : null;
        ProjectAssignment assignment = new ProjectAssignment();
        assignment.setUserId(user.id());
        assignment.setStudentName(user.name());
        assignment.setProjectId(projectId);
        assignment.setProjectTitle(project.getTitle());
        assignment.setStatus(ProjectAssignment.Status.IN_PROGRESS);
        assignment.setUsageId(usageId);
        try {
            assignment = mongo.insert(assignment);
        } catch (DuplicateKeyException enrolledInParallel) {
            entitlements.release(usageId);
            throw alreadyEnrolled();
        }
        activities.record(user.id(), ActivityType.PROJECT_ENROLLED, "Started project " + project.getTitle(), projectId);
        return assignment;
    }

    public ProjectAssignment setMilestone(String userId, String projectId, String milestoneKey, boolean completed) {
        ProjectAssignment assignment = requireAssignment(userId, projectId);
        Project project = mongo.findById(projectId, Project.class);
        if (project == null || project.getMilestones().stream().noneMatch(m -> m.key().equals(milestoneKey))) {
            throw ApiException.notFound("MILESTONE_NOT_FOUND", "Milestone not found");
        }
        if (completed) {
            assignment.getCompletedMilestones().add(milestoneKey);
        } else {
            assignment.getCompletedMilestones().remove(milestoneKey);
        }
        return mongo.save(assignment);
    }

    /** A submission is a request for review, so it needs the PROJECT_REVIEWS entitlement for premium projects. */
    public ProjectSubmission submit(String userId, String projectId, SubmitRequest request) {
        ProjectAssignment assignment = requireAssignment(userId, projectId);
        Project project = mongo.findById(projectId, Project.class);
        if (project == null || project.isPremium()) {
            entitlements.require(userId, FeatureKeys.PROJECT_REVIEWS);
        }
        files.requireOwned(request.attachments(), userId);
        ProjectAssignment claimed = mongo.findAndModify(Query.query(Criteria.where("id").is(assignment.getId())
                        .and("status").in(ProjectAssignment.Status.IN_PROGRESS, ProjectAssignment.Status.CHANGES_REQUESTED)),
                new Update().set("status", ProjectAssignment.Status.SUBMITTED),
                FindAndModifyOptions.options().returnNew(true), ProjectAssignment.class);
        if (claimed == null) {
            throw ApiException.conflict("NOT_SUBMITTABLE", "This project is already waiting for review or completed");
        }
        ProjectSubmission submission = new ProjectSubmission();
        submission.setAssignmentId(assignment.getId());
        submission.setUserId(userId);
        submission.setProjectId(projectId);
        submission.setRepositoryUrl(request.repositoryUrl());
        submission.setDeployedUrl(request.deployedUrl());
        submission.setNotes(request.notes());
        submission.setAttachments(request.attachments() == null ? List.of() : request.attachments());
        submission = mongo.insert(submission);
        activities.record(userId, ActivityType.PROJECT_SUBMITTED, "Submitted project " + assignment.getProjectTitle(), projectId);
        return submission;
    }

    public List<ProjectAssignment> myProjects(String userId) {
        return mongo.find(Query.query(Criteria.where("userId").is(userId)).with(Sort.by(Sort.Direction.DESC, "createdAt")), ProjectAssignment.class);
    }

    public AssignmentDetails myProject(String userId, String projectId) {
        return details(requireAssignment(userId, projectId));
    }

    // ---- mentor and admin -----------------------------------------------------------------------------

    /** Projects assigned to this mentor plus submitted ones that nobody has taken yet. */
    public PageResponse<ProjectAssignment> forMentor(AuthUser user, ProjectAssignment.Status status, int page, int size) {
        Criteria criteria = new Criteria().orOperator(Criteria.where("mentorId").is(mentors.require(user).getId()),
                Criteria.where("mentorId").is(null).and("status").is(ProjectAssignment.Status.SUBMITTED));
        Query query = Query.query(criteria);
        if (status != null) {
            query.addCriteria(Criteria.where("status").is(status));
        }
        return PageResponse.find(mongo, query, ProjectAssignment.class, page, size, Sort.by("updatedAt"));
    }

    public AssignmentDetails detailsForMentor(AuthUser user, String assignmentId) {
        return details(requireForMentor(mentors.require(user), assignmentId));
    }

    public ProjectReview review(AuthUser user, String assignmentId, ReviewRequest request) {
        Mentor mentor = mentors.require(user);
        requireForMentor(mentor, assignmentId);
        boolean approved = request.decision() == ProjectReview.Decision.APPROVED;
        ProjectSubmission submission = mongo.findOne(Query.query(Criteria.where("assignmentId").is(assignmentId))
                .with(Sort.by(Sort.Direction.DESC, "createdAt")), ProjectSubmission.class);
        Update update = new Update().set("mentorId", mentor.getId())
                .set("status", approved ? ProjectAssignment.Status.COMPLETED : ProjectAssignment.Status.CHANGES_REQUESTED);
        if (approved) {
            update.set("completedAt", Instant.now());
        }
        ProjectAssignment assignment = submission == null ? null : mongo.findAndModify(Query.query(Criteria.where("id").is(assignmentId)
                .and("status").is(ProjectAssignment.Status.SUBMITTED)), update, FindAndModifyOptions.options().returnNew(true), ProjectAssignment.class);
        if (assignment == null) {
            throw ApiException.conflict("NOTHING_TO_REVIEW", "This project is not waiting for a review");
        }
        ProjectReview review = new ProjectReview();
        review.setAssignmentId(assignmentId);
        review.setSubmissionId(submission.getId());
        review.setMentorId(mentor.getId());
        review.setMentorName(mentor.getName());
        review.setDecision(request.decision());
        review.setRating(request.rating());
        review.setFeedback(request.feedback());
        review.setImprovements(request.improvements() == null ? List.of() : request.improvements());
        review = mongo.insert(review);
        mongo.updateFirst(Query.query(Criteria.where("id").is(submission.getId())), new Update().set("reviewed", true), ProjectSubmission.class);
        notifications.send(assignment.getUserId(), NotificationType.PROJECT_REVIEWED,
                approved ? "Project approved: " + assignment.getProjectTitle() : "Changes requested: " + assignment.getProjectTitle(),
                mentor.getName() + " reviewed your project.", assignment.getProjectId());
        if (approved) {
            activities.recordOnce("project:" + assignmentId, assignment.getUserId(), ActivityType.PROJECT_COMPLETED,
                    "Completed project " + assignment.getProjectTitle(), assignment.getProjectId());
        }
        return review;
    }

    public ProjectAssignment assignMentor(String assignmentId, String mentorId) {
        mentors.requireActive(mentorId);
        ProjectAssignment assignment = mongo.findAndModify(Query.query(Criteria.where("id").is(assignmentId)),
                new Update().set("mentorId", mentorId), FindAndModifyOptions.options().returnNew(true), ProjectAssignment.class);
        if (assignment == null) {
            throw ApiException.notFound("ASSIGNMENT_NOT_FOUND", "Project assignment not found");
        }
        return assignment;
    }

    // ---- helpers --------------------------------------------------------------------------------------

    private ProjectAssignment requireForMentor(Mentor mentor, String assignmentId) {
        ProjectAssignment a = mongo.findById(assignmentId, ProjectAssignment.class);
        if (a == null || (a.getMentorId() != null && !a.getMentorId().equals(mentor.getId()))) {
            throw ApiException.notFound("ASSIGNMENT_NOT_FOUND", "Project assignment not found");
        }
        return a;
    }

    private AssignmentDetails details(ProjectAssignment a) {
        Query byAssignment = Query.query(Criteria.where("assignmentId").is(a.getId())).with(Sort.by(Sort.Direction.DESC, "createdAt"));
        Project project = mongo.findById(a.getProjectId(), Project.class);
        return new AssignmentDetails(a, project == null ? null : view(project, true),
                mongo.find(byAssignment, ProjectSubmission.class), mongo.find(byAssignment, ProjectReview.class));
    }

    private static ProjectView view(Project p, boolean enrolled) {
        return new ProjectView(p.getId(), p.getTitle(), p.getSummary(), p.getDescription(), p.getDifficulty(), p.getCategoryCodes(),
                p.getTechStack(), p.getRequirements(), p.getMilestones(), p.isPremium(), enrolled, enrolled ? p.getMaterials() : null);
    }

    private Project requirePublished(String id) {
        Project project = mongo.findById(id, Project.class);
        if (project == null || project.getStatus() != PublishStatus.PUBLISHED) {
            throw ApiException.notFound("PROJECT_NOT_FOUND", "Project not found");
        }
        return project;
    }

    private ProjectAssignment findAssignment(String userId, String projectId) {
        return mongo.findOne(Query.query(Criteria.where("userId").is(userId).and("projectId").is(projectId)), ProjectAssignment.class);
    }

    private ProjectAssignment requireAssignment(String userId, String projectId) {
        ProjectAssignment assignment = findAssignment(userId, projectId);
        if (assignment == null) {
            throw ApiException.notFound("NOT_ENROLLED", "You are not enrolled in this project");
        }
        return assignment;
    }

    private static ApiException alreadyEnrolled() {
        return ApiException.conflict("ALREADY_ENROLLED", "You are already enrolled in this project");
    }
}
