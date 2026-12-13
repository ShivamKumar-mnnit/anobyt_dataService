package in.anobyt.dataservice.support;

import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.booking.BookableSlot;
import in.anobyt.dataservice.booking.BookingRequest;
import in.anobyt.dataservice.booking.BookingService;
import in.anobyt.dataservice.booking.SlotView;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.pricing.FeatureKeys;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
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

@Tag(name = "One-to-one support")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SupportController {

    private final BookingService bookings;
    private final NotificationService notifications;

    public record CompletionRequest(@NotBlank @Size(max = 4000) String notes) {
    }

    public record SessionNotes(String sessionId, String notes) {
    }

    @GetMapping("/support/sessions")
    public PageResponse<SlotView> available(AuthUser user, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bookings.available(user, SupportSession.class, page, size);
    }

    @PostMapping("/support/sessions/book")
    @ResponseStatus(HttpStatus.CREATED)
    public SlotView book(AuthUser user, @Valid @RequestBody BookingRequest request) {
        return bookings.book(user, SupportSession.class, FeatureKeys.ONE_TO_ONE_SESSIONS, ActivityType.SUPPORT_SESSION_BOOKED, request);
    }

    @GetMapping("/support/sessions/my-sessions")
    public PageResponse<SlotView> mine(AuthUser user, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bookings.mine(user.id(), SupportSession.class, page, size);
    }

    @GetMapping("/support/sessions/{id}/notes")
    public SessionNotes notes(AuthUser user, @PathVariable String id) {
        SupportSession session = bookings.require(SupportSession.class, id);
        if (!user.id().equals(session.getStudentId())) {
            throw ApiException.notFound("SESSION_NOT_FOUND", "Session not found");
        }
        return new SessionNotes(id, session.getMentorNotes());
    }

    @PostMapping("/support/sessions/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(AuthUser user, @PathVariable String id) {
        bookings.cancelByStudent(user.id(), SupportSession.class, id);
    }

    @Tag(name = "Mentor workspace")
    @GetMapping("/mentor/support-sessions")
    public PageResponse<SupportSession> forMentor(AuthUser user, @RequestParam(required = false) BookableSlot.Status status,
                                                  @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bookings.forMentor(user, SupportSession.class, status, page, size);
    }

    @Tag(name = "Mentor workspace")
    @PostMapping("/mentor/support-sessions/{id}/complete")
    public SupportSession complete(AuthUser user, @PathVariable String id, @Valid @RequestBody CompletionRequest request) {
        bookings.requireForMentor(user, SupportSession.class, id);
        SupportSession session = bookings.close(SupportSession.class, id, BookableSlot.Status.COMPLETED, new Update().set("mentorNotes", request.notes()));
        notifications.send(session.getStudentId(), NotificationType.FEEDBACK_AVAILABLE, "Session notes: " + session.getTitle(),
                "Your mentor added notes to your session.", id);
        return session;
    }

    @Tag(name = "Mentor workspace")
    @PostMapping("/mentor/support-sessions/{id}/no-show")
    public SupportSession noShow(AuthUser user, @PathVariable String id) {
        bookings.requireForMentor(user, SupportSession.class, id);
        return bookings.close(SupportSession.class, id, BookableSlot.Status.NO_SHOW, new Update());
    }
}
