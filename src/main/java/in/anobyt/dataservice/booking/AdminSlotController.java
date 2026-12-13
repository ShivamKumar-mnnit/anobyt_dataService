package in.anobyt.dataservice.booking;

import org.springframework.data.mongodb.core.query.Criteria;
import in.anobyt.dataservice.batches.AdminScope;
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
    private final AdminScope scope;

    protected AdminSlotController(MongoTemplate mongo, Class<T> type, BookingService bookings, MentorService mentors,
                                  ReferenceDataService referenceData, AdminScope scope) {
        super(mongo, type);
        this.slotType = type;
        this.bookings = bookings;
        this.mentors = mentors;
        this.referenceData = referenceData;
        this.scope = scope;
    }

    @PostMapping("/{id}/cancel")
    public T cancel(@PathVariable String id) {
        require(id);
        return bookings.cancelByStaff(slotType, id);
    }

    /** Free slots, and those booked by students the administrator may see. */
    @Override
    protected Criteria scope() {
        return scope.isSuperAdmin() ? null : new Criteria().orOperator(Criteria.where("studentId").is(null),
                Criteria.where("studentId").in(scope.studentIds()));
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
