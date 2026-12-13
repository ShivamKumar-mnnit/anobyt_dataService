package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.student.ReferenceDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Tag(name = "Admin - Requests and batches")
@RestController
@RequestMapping("/api/v1/admin/batches")
public class AdminBatchController extends AdminCrudController<Batch> {

    private final ReferenceDataService referenceData;
    private final MentorService mentors;
    private final BatchService batches;
    private final AdminScope scope;

    public record MemberRequest(@NotBlank String userId) {
    }

    public record EmailsRequest(@NotEmpty @Size(max = 1000) List<@NotNull String> emails) {
    }

    /** The frontend puts its own address in front of {@code path}. */
    public record JoinLink(String joinCode, String path) {
    }

    public AdminBatchController(MongoTemplate mongo, ReferenceDataService referenceData, MentorService mentors, BatchService batches,
                                AdminScope scope) {
        super(mongo, Batch.class);
        this.referenceData = referenceData;
        this.mentors = mentors;
        this.batches = batches;
        this.scope = scope;
    }

    @GetMapping("/{id}/members")
    public List<BatchMember> members(@PathVariable String id) {
        require(id);
        return mongo.find(Query.query(Criteria.where("batchId").is(id)).with(Sort.by("name")), BatchMember.class);
    }

    @Operation(summary = "Add a student (userId from /admin/students). Also possible while the batch is CLOSED")
    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public List<BatchMember> addMember(@PathVariable String id, @Valid @RequestBody MemberRequest request) {
        require(id);
        batches.addStudent(request.userId(), id);
        return members(id);
    }

    @Operation(summary = "Add students by email. Only people who already use the platform are added; the others are listed in the answer")
    @PostMapping("/{id}/members/emails")
    public BatchService.AddResult addByEmail(@PathVariable String id, @Valid @RequestBody EmailsRequest request) {
        require(id);
        return batches.addEmails(id, request.emails(), false);
    }

    @Operation(summary = "Add all emails of an .xlsx or .csv file. People who are not on the platform yet become members when they sign up")
    @PostMapping(path = "/{id}/members/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BatchService.AddResult importFile(@PathVariable String id, @RequestPart("file") MultipartFile file) throws IOException {
        require(id);
        return batches.addEmails(id, EmailList.read(file.getBytes()), true);
    }

    @Operation(summary = "Imported emails whose owners have not signed in yet")
    @GetMapping("/{id}/invites")
    public List<BatchInvite> invites(@PathVariable String id) {
        require(id);
        return batches.invites(id);
    }

    @DeleteMapping("/{id}/invites/{inviteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeInvite(@PathVariable String id, @PathVariable String inviteId) {
        require(id);
        batches.removeInvite(id, inviteId);
    }

    @Operation(summary = "Create the join link. Repeating it replaces the link; the old one stops working")
    @PostMapping("/{id}/join-link")
    public JoinLink createJoinLink(@PathVariable String id) {
        require(id);
        String code = batches.newJoinCode(id).getJoinCode();
        return new JoinLink(code, "/join-batch/" + code);
    }

    @DeleteMapping("/{id}/join-link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeJoinLink(@PathVariable String id) {
        require(id);
        batches.removeJoinCode(id);
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable String id, @PathVariable String userId) {
        require(id);
        batches.leave(userId, id);
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "categoryCode", "mentorId", "adminEmail");
    }

    /** An administrator works with their own batches only. */
    @Override
    protected Criteria scope() {
        return scope.isSuperAdmin() ? null : Criteria.where("adminEmail").is(scope.email());
    }

    @Override
    protected List<String> searchFields() {
        return List.of("name");
    }

    @Override
    protected void validate(Batch incoming, Batch existing) {
        if (!scope.isSuperAdmin()) {
            incoming.setAdminEmail(scope.email());
        }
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
        incoming.setJoinCode(existing.getJoinCode());
        incoming.setRequestedBy(existing.getRequestedBy());
        incoming.setRequestId(existing.getRequestId());
    }

    @Override
    protected void checkDelete(Batch existing) {
        Query ofBatch = Query.query(Criteria.where("batchId").is(existing.getId()));
        if (mongo.exists(ofBatch, BatchMember.class) || mongo.exists(ofBatch, BatchInvite.class)) {
            throw ApiException.conflict("IN_USE", "This batch has members. Set status=CANCELLED instead");
        }
    }
}
