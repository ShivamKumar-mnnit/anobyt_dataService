package in.anobyt.dataservice.support;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.booking.AdminSlotController;
import in.anobyt.dataservice.booking.BookingService;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.student.ReferenceDataService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin - Sessions and workshops")
@RestController
@RequestMapping("/api/v1/admin/support-sessions")
public class AdminSupportController extends AdminSlotController<SupportSession> {

    public AdminSupportController(MongoTemplate mongo, BookingService bookings, MentorService mentors, ReferenceDataService referenceData,
                                    AdminScope scope) {
        super(mongo, SupportSession.class, bookings, mentors, referenceData, scope);
    }

    @Override
    protected void carryOver(SupportSession existing, SupportSession incoming) {
        super.carryOver(existing, incoming);
        incoming.setMentorNotes(existing.getMentorNotes());
    }
}
