package in.anobyt.dataservice.mentors;

import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.student.ReferenceDataService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Tag(name = "Admin - Mentors")
@RestController
@RequestMapping("/api/v1/admin/mentors")
public class AdminMentorController extends AdminCrudController<Mentor> {

    private final ReferenceDataService referenceData;

    public AdminMentorController(MongoTemplate mongo, ReferenceDataService referenceData) {
        super(mongo, Mentor.class);
        this.referenceData = referenceData;
    }

    @Override
    protected Set<String> filters() {
        return Set.of("active", "categoryCodes");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("name", "email");
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("name");
    }

    @Override
    protected void validate(Mentor incoming, Mentor existing) {
        referenceData.requireCategories(incoming.getCategoryCodes());
        incoming.setEmail(incoming.getEmail().toLowerCase(Locale.ROOT));
    }

    @Override
    protected void carryOver(Mentor existing, Mentor incoming) {
        // A new e-mail address means a different login account, so the link is made again at the next sign-in.
        if (existing.getEmail().equalsIgnoreCase(incoming.getEmail())) {
            incoming.setUserId(existing.getUserId());
        }
    }
}
