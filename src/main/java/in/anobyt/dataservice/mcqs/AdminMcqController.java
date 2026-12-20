package in.anobyt.dataservice.mcqs;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.problems.Problem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/** Same rules as for coding problems: administrators work for their own batches, super administrators for everybody. */
@Tag(name = "Admin - MCQs")
@RestController
@RequestMapping("/api/v1/admin/mcqs")
public class AdminMcqController extends AdminCrudController<Mcq> {

    private final NotificationService notifications;
    private final AdminScope scope;

    @Schema(name = "McqStatusRequest")
    public record StatusRequest(@NotNull Problem.Status status, @Size(max = 2000) String note,
                                /* with PUBLISHED: publish for this batch only */ @Size(max = 50) String batchId) {
    }

    public AdminMcqController(MongoTemplate mongo, NotificationService notifications, AdminScope scope) {
        super(mongo, Mcq.class);
        this.notifications = notifications;
        this.scope = scope;
    }

    @Operation(summary = "Approve (PUBLISHED), reject (REJECTED) or archive a question")
    @PutMapping("/{id}/status")
    public Mcq setStatus(@PathVariable String id, @Valid @RequestBody StatusRequest request) {
        Mcq mcq = require(id);
        boolean changed = mcq.getStatus() != request.status();
        if (request.status() == Problem.Status.PUBLISHED) {
            if (request.batchId() != null && !request.batchId().isBlank()) {
                scope.requireBatch(request.batchId());
                mcq.setBatchId(request.batchId());
            } else if (mcq.getBatchId() == null && !scope.isSuperAdmin()) {
                mcq.setBatchId(scope.onlyBatchOf(mcq.getAuthorId()));
            }
        }
        mcq.setStatus(request.status());
        mcq.setReviewNote(request.note());
        mcq = mongo.save(mcq);
        if (changed && mcq.getAuthorId() != null
                && (request.status() == Problem.Status.PUBLISHED || request.status() == Problem.Status.REJECTED)) {
            boolean published = request.status() == Problem.Status.PUBLISHED;
            notifications.send(mcq.getAuthorId(), NotificationType.REQUEST_DECIDED,
                    (published ? "Question published: " : "Question not accepted: ") + McqService.shorten(mcq.getQuestion()),
                    request.note() == null ? "Your question was reviewed." : request.note(), id);
        }
        return mcq;
    }

    /** Questions of the administrator's batches, and questions waiting for review that were added by students in them. */
    @Override
    protected Criteria scope() {
        return scope.isSuperAdmin() ? null : new Criteria().orOperator(
                Criteria.where("batchId").in(scope.batchIds()),
                Criteria.where("batchId").is(null).and("status").in(Problem.Status.PENDING_REVIEW, Problem.Status.REJECTED)
                        .and("authorId").in(scope.studentIds()));
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "type", "difficulty", "topics", "authorId", "batchId");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("question");
    }

    @Override
    protected void validate(Mcq incoming, Mcq existing) {
        incoming.requireValidAnswerKey();
        boolean forEverybody = incoming.getBatchId() == null;
        boolean audienceChanged = existing == null ? forEverybody : forEverybody != (existing.getBatchId() == null);
        if (audienceChanged && !scope.isSuperAdmin()) {
            throw existing == null
                    ? ApiException.badRequest("BATCH_REQUIRED", "Choose the batch this question is for. Only a super administrator can add questions for everybody")
                    : ApiException.forbidden("SUPER_ADMIN_REQUIRED", "Only a super administrator can change whether a question is for everybody or for a batch");
        }
        if (!forEverybody) {
            scope.requireBatch(incoming.getBatchId());
        }
        if (existing == null) {
            incoming.setStatus(Problem.Status.PUBLISHED);
            incoming.setAuthorName("Anobyt");
        }
    }

    @Override
    protected void carryOver(Mcq existing, Mcq incoming) {
        incoming.setStatus(existing.getStatus());
        incoming.setAuthorId(existing.getAuthorId());
        incoming.setAuthorName(existing.getAuthorName());
        incoming.setReviewNote(existing.getReviewNote());
    }

    /** Tests keep their own copy of the question, so they are not affected. */
    @Override
    protected void checkDelete(Mcq existing) {
        mongo.remove(Query.query(Criteria.where("mcqId").is(existing.getId())), McqAnswer.class);
    }
}
