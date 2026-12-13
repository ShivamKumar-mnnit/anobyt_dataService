package in.anobyt.dataservice.workshops;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.student.ReferenceDataService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@Tag(name = "Admin - Sessions and workshops")
@RestController
@RequestMapping("/api/v1/admin/workshops")
public class AdminWorkshopController extends AdminCrudController<Workshop> {

    private final ReferenceDataService referenceData;
    private final MentorService mentors;
    private final WorkshopService service;
    private final AdminScope scope;

    public record AttendanceUpdate(boolean attended) {
    }

    public AdminWorkshopController(MongoTemplate mongo, ReferenceDataService referenceData, MentorService mentors, WorkshopService service,
                                   AdminScope scope) {
        super(mongo, Workshop.class);
        this.referenceData = referenceData;
        this.mentors = mentors;
        this.service = service;
        this.scope = scope;
    }

    @GetMapping("/{id}/registrations")
    public List<WorkshopRegistration> registrations(@PathVariable String id) {
        return mongo.find(scope.limit(Query.query(Criteria.where("workshopId").is(id)), "userId", null).with(Sort.by("studentName")), WorkshopRegistration.class);
    }

    @PutMapping("/{id}/registrations/{registrationId}/attendance")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void attendance(@PathVariable String id, @PathVariable String registrationId, @RequestBody AttendanceUpdate update) {
        long matched = mongo.updateFirst(scope.limit(Query.query(Criteria.where("id").is(registrationId).and("workshopId").is(id)), "userId", null),
                new Update().set("attended", update.attended()), WorkshopRegistration.class).getMatchedCount();
        if (matched == 0) {
            throw ApiException.notFound("NOT_FOUND", "Registration not found");
        }
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "access", "categoryCodes");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title", "topic");
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by(Sort.Direction.DESC, "startsAt");
    }

    @Override
    protected void validate(Workshop incoming, Workshop existing) {
        referenceData.requireCategories(incoming.getCategoryCodes());
        if (incoming.getMentorId() != null) {
            mentors.requireActive(incoming.getMentorId());
        }
    }

    @Override
    protected void carryOver(Workshop existing, Workshop incoming) {
        incoming.setRegisteredCount(existing.getRegisteredCount());
    }

    @Override
    protected void afterChange(Workshop saved) {
        if (saved.getStatus() == Workshop.Status.CANCELLED) {
            service.refundRegistrations(saved);
        }
    }

    @Override
    protected void checkDelete(Workshop existing) {
        if (mongo.exists(Query.query(Criteria.where("workshopId").is(existing.getId())), WorkshopRegistration.class)) {
            throw ApiException.conflict("IN_USE", "Students are registered. Set status=CANCELLED instead");
        }
    }
}
