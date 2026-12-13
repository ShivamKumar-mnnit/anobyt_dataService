package in.anobyt.dataservice.booking;

import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.student.ReferenceDataService;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public abstract class AdminSlotController<T extends BookableSlot> extends AdminCrudController<T> {

    private final Class<T> slotType;
    private final BookingService bookings;
    private final MentorService mentors;
    private final ReferenceDataService referenceData;

    protected AdminSlotController(MongoTemplate mongo, Class<T> type, BookingService bookings, MentorService mentors,
                                  ReferenceDataService referenceData) {
        super(mongo, type);
        this.slotType = type;
        this.bookings = bookings;
        this.mentors = mentors;
        this.referenceData = referenceData;
    }

    @PostMapping("/{id}/cancel")
    public T cancel(@PathVariable String id) {
        return bookings.cancelByStaff(slotType, id);
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "mentorId", "studentId", "type");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title", "studentName");
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by(Sort.Direction.DESC, "startsAt");
    }

    @Override
    protected void validate(T incoming, T existing) {
        mentors.requireActive(incoming.getMentorId());
        referenceData.requireCategories(incoming.getCategoryCodes());
        if (existing == null && !incoming.getStartsAt().isAfter(Instant.now())) {
            throw ApiException.badRequest("START_IN_PAST", "startsAt must be in the future");
        }
    }

    @Override
    protected void carryOver(T existing, T incoming) {
        incoming.setStatus(existing.getStatus());
        incoming.setStudentId(existing.getStudentId());
        incoming.setStudentName(existing.getStudentName());
        incoming.setStudentNote(existing.getStudentNote());
        incoming.setBookedAt(existing.getBookedAt());
        incoming.setUsageId(existing.getUsageId());
    }

    @Override
    protected void checkDelete(T existing) {
        if (existing.getStudentId() != null) {
            throw ApiException.conflict("IN_USE", "This session was booked. Cancel it instead");
        }
    }
}
