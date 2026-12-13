package in.anobyt.dataservice.career;

import io.swagger.v3.oas.annotations.media.Schema;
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
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.StudentProfile;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/** Resume, LinkedIn, GitHub and portfolio reviews. */
@Tag(name = "Career studio")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CareerController {

    private final MongoTemplate mongo;
    private final EntitlementService entitlements;
    private final FileService files;
    private final MentorService mentors;
    private final NotificationService notifications;
    private final ActivityService activities;

    /** Give a link, an uploaded file, or both. */
    @Schema(name = "CareerReviewRequest")
    public record ReviewRequest(@NotNull CareerReview.Type type, @StudentProfile.Url String url, String fileId,
                                @Size(max = 150) String targetRole, @Size(max = 2000) String notes) {
    }

    @Schema(name = "CareerFeedbackRequest")
    public record FeedbackRequest(@Min(0) @Max(100) Integer score, @NotBlank @Size(max = 8000) String feedback,
                                  @Size(max = 30) List<@NotBlank String> improvements) {
    }

    @PostMapping("/career/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public CareerReview request(AuthUser user, @Valid @RequestBody ReviewRequest request) {
        if (request.url() == null && request.fileId() == null) {
            throw ApiException.badRequest("NOTHING_TO_REVIEW", "Send a url or a fileId");
        }
        if (request.fileId() != null) {
            files.requireOwned(List.of(request.fileId()), user.id());
        }
        CareerReview review = new CareerReview();
        review.setUsageId(entitlements.consume(user.id(), request.type().featureKey()));
        review.setUserId(user.id());
        review.setStudentName(user.name());
        review.setType(request.type());
        review.setUrl(request.url());
        review.setFileId(request.fileId());
        review.setTargetRole(request.targetRole());
        review.setNotes(request.notes());
        review.setStatus(CareerReview.Status.REQUESTED);
        review = mongo.insert(review);
        activities.record(user.id(), ActivityType.CAREER_REVIEW_REQUESTED,
                "Requested a " + request.type().name().toLowerCase() + " review", review.getId());
        return review;
    }

    @GetMapping("/career/reviews")
    public PageResponse<CareerReview> mine(AuthUser user, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.find(mongo, Query.query(Criteria.where("userId").is(user.id())), CareerReview.class, page, size,
                Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    /** Withdraw a request that nobody has reviewed yet; the use is given back. */
    @PostMapping("/career/reviews/{id}/withdraw")
    public CareerReview withdraw(AuthUser user, @PathVariable String id) {
        CareerReview withdrawn = mongo.findAndModify(Query.query(Criteria.where("id").is(id).and("userId").is(user.id())
                        .and("status").is(CareerReview.Status.REQUESTED)), new Update().set("status", CareerReview.Status.WITHDRAWN),
                FindAndModifyOptions.options().returnNew(true), CareerReview.class);
        if (withdrawn == null) {
            throw ApiException.conflict("INVALID_STATUS", "This request can no longer be withdrawn");
        }
        entitlements.release(withdrawn.getUsageId());
        return withdrawn;
    }

    @Tag(name = "Mentor workspace")
    @GetMapping("/mentor/career-reviews")
    public PageResponse<CareerReview> queue(@RequestParam(defaultValue = "REQUESTED") CareerReview.Status status,
                                            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return list(status, page, size);
    }

    @Tag(name = "Mentor workspace")
    @PostMapping("/mentor/career-reviews/{id}/feedback")
    public CareerReview feedback(AuthUser user, @PathVariable String id, @Valid @RequestBody FeedbackRequest request) {
        Mentor mentor = mentors.require(user);
        CareerReview review = mongo.findAndModify(Query.query(Criteria.where("id").is(id).and("status").is(CareerReview.Status.REQUESTED)),
                new Update().set("status", CareerReview.Status.REVIEWED).set("mentorId", mentor.getId()).set("mentorName", mentor.getName())
                        .set("score", request.score()).set("feedback", request.feedback()).set("improvements", request.improvements())
                        .set("reviewedAt", Instant.now()), FindAndModifyOptions.options().returnNew(true), CareerReview.class);
        if (review == null) {
            throw ApiException.conflict("INVALID_STATUS", "This request is not waiting for a review");
        }
        notifications.send(review.getUserId(), NotificationType.FEEDBACK_AVAILABLE, "Your " + review.getType().name().toLowerCase() + " review is ready",
                mentor.getName() + " reviewed it.", id);
        return review;
    }

    @Tag(name = "Admin - Doubts and career reviews")
    @GetMapping("/admin/career-reviews")
    public PageResponse<CareerReview> all(@RequestParam(required = false) CareerReview.Status status,
                                          @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return list(status, page, size);
    }

    private PageResponse<CareerReview> list(CareerReview.Status status, int page, int size) {
        Query query = status == null ? new Query() : Query.query(Criteria.where("status").is(status));
        return PageResponse.find(mongo, query, CareerReview.class, page, size, Sort.by("createdAt"));
    }
}
