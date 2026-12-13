package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.student.ReferenceDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@Tag(name = "Admin - Requests and batches")
@RestController
@RequestMapping("/api/v1/admin/batches")
public class AdminBatchController extends AdminCrudController<Batch> {

    private final ReferenceDataService referenceData;
    private final MentorService mentors;
    private final BatchService batches;

    public record MemberRequest(@NotBlank String userId) {
    }

    public AdminBatchController(MongoTemplate mongo, ReferenceDataService referenceData, MentorService mentors, BatchService batches) {
        super(mongo, Batch.class);
        this.referenceData = referenceData;
        this.mentors = mentors;
        this.batches = batches;
    }

    @GetMapping("/{id}/members")
    public List<BatchMember> members(@PathVariable String id) {
        return mongo.find(Query.query(Criteria.where("batchId").is(id)).with(Sort.by("name")), BatchMember.class);
    }

    @Operation(summary = "Add a student (userId from /admin/students). Also possible while the batch is CLOSED")
    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public List<BatchMember> addMember(@PathVariable String id, @Valid @RequestBody MemberRequest request) {
        batches.addStudent(request.userId(), id);
        return members(id);
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable String id, @PathVariable String userId) {
        batches.leave(userId, id);
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "categoryCode", "mentorId");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("name");
    }

    @Override
    protected void validate(Batch incoming, Batch existing) {
        referenceData.requireCategory(incoming.getCategoryCode());
        if (incoming.getTrackCode() != null) {
            referenceData.requireTrack(incoming.getTrackCode(), incoming.getCategoryCode());
        }
        if (incoming.getMentorId() != null) {
            mentors.requireActive(incoming.getMentorId());
        }
        if (incoming.getEndDate() != null && incoming.getEndDate().isBefore(incoming.getStartDate())) {
            throw ApiException.badRequest("INVALID_DATES", "endDate must not be before startDate");
        }
    }

    @Override
    protected void carryOver(Batch existing, Batch incoming) {
        incoming.setMemberCount(existing.getMemberCount());
        incoming.setRequestedBy(existing.getRequestedBy());
        incoming.setRequestId(existing.getRequestId());
    }

    @Override
    protected void checkDelete(Batch existing) {
        if (mongo.exists(Query.query(Criteria.where("batchId").is(existing.getId())), BatchMember.class)) {
            throw ApiException.conflict("IN_USE", "This batch has members. Set status=CANCELLED instead");
        }
    }
}
