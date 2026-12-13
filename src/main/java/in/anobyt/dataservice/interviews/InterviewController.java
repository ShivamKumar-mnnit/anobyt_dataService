package in.anobyt.dataservice.interviews;

import io.swagger.v3.oas.annotations.media.Schema;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.booking.BookableSlot;
import in.anobyt.dataservice.booking.BookingRequest;
import in.anobyt.dataservice.booking.BookingService;
import in.anobyt.dataservice.booking.SlotView;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.pricing.FeatureKeys;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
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

import java.util.List;

@Tag(name = "Interviews")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class InterviewController {

    private final BookingService bookings;
    private final MentorService mentors;
    private final NotificationService notifications;
    private final MongoTemplate mongo;

    public record Criterion(@NotBlank @Size(max = 100) String name, @Min(1) @Max(5) int score, @Size(max = 1000) String comment) {
    }

    @Schema(name = "InterviewFeedbackRequest")
    public record FeedbackRequest(@Min(1) @Max(5) int overallRating, @Size(max = 20) List<@Valid Criterion> criteria,
                                  @Size(max = 4000) String strengths, @Size(max = 4000) String improvements,
                                  @NotBlank @Size(max = 4000) String summary) {
    }

    @GetMapping("/interviews")
    public PageResponse<SlotView> available(AuthUser user, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bookings.available(user, Interview.class, page, size);
    }

    @PostMapping("/interviews/book")
    @ResponseStatus(HttpStatus.CREATED)
    public SlotView book(AuthUser user, @Valid @RequestBody BookingRequest request) {
        return bookings.book(user, Interview.class, FeatureKeys.MOCK_INTERVIEWS, ActivityType.INTERVIEW_BOOKED, request);
    }

    @GetMapping("/interviews/my-sessions")
    public PageResponse<SlotView> mine(AuthUser user, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bookings.mine(user.id(), Interview.class, page, size);
    }

    @PostMapping("/interviews/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(AuthUser user, @PathVariable String id) {
        bookings.cancelByStudent(user.id(), Interview.class, id);
    }

    @GetMapping("/interviews/{id}/feedback")
    public InterviewFeedback feedback(AuthUser user, @PathVariable String id) {
        InterviewFeedback feedback = mongo.findOne(Query.query(Criteria.where("interviewId").is(id).and("studentId").is(user.id())), InterviewFeedback.class);
        if (feedback == null) {
            throw ApiException.notFound("FEEDBACK_NOT_FOUND", "There is no feedback for this interview yet");
        }
        return feedback;
    }

    @Tag(name = "Mentor workspace")
    @GetMapping("/mentor/interviews")
    public PageResponse<Interview> forMentor(AuthUser user, @RequestParam(required = false) BookableSlot.Status status,
                                             @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bookings.forMentor(user, Interview.class, status, page, size);
    }

    /** Giving feedback also completes the interview. */
    @Tag(name = "Mentor workspace")
    @PostMapping("/mentor/interviews/{id}/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    public InterviewFeedback giveFeedback(AuthUser user, @PathVariable String id, @Valid @RequestBody FeedbackRequest request) {
        bookings.requireForMentor(user, Interview.class, id);
        Interview interview = bookings.close(Interview.class, id, BookableSlot.Status.COMPLETED, new Update());
        InterviewFeedback feedback = new InterviewFeedback();
        feedback.setInterviewId(id);
        feedback.setStudentId(interview.getStudentId());
        feedback.setMentorId(interview.getMentorId());
        feedback.setMentorName(mentors.nameOf(interview.getMentorId()));
        feedback.setOverallRating(request.overallRating());
        feedback.setCriteria(request.criteria() == null ? List.of() : request.criteria());
        feedback.setStrengths(request.strengths());
        feedback.setImprovements(request.improvements());
        feedback.setSummary(request.summary());
        feedback = mongo.insert(feedback);
        notifications.send(interview.getStudentId(), NotificationType.FEEDBACK_AVAILABLE, "Feedback: " + interview.getTitle(),
                "Your interview feedback is available.", id);
        return feedback;
    }

    @Tag(name = "Mentor workspace")
    @PostMapping("/mentor/interviews/{id}/no-show")
    public Interview noShow(AuthUser user, @PathVariable String id) {
        bookings.requireForMentor(user, Interview.class, id);
        return bookings.close(Interview.class, id, BookableSlot.Status.NO_SHOW, new Update());
    }
}
