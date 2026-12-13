package in.anobyt.dataservice.interviews;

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
@RequestMapping("/api/v1/admin/interviews")
public class AdminInterviewController extends AdminSlotController<Interview> {

    public AdminInterviewController(MongoTemplate mongo, BookingService bookings, MentorService mentors, ReferenceDataService referenceData,
                                    AdminScope scope) {
        super(mongo, Interview.class, bookings, mentors, referenceData, scope);
    }
}
