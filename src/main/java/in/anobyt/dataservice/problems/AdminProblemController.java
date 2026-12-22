package in.anobyt.dataservice.problems;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import io.swagger.v3.oas.annotations.Operation;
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

/**
 * Problems created here are published at once. A super administrator adds problems for everybody (no batchId) or for a
 * batch. An administrator adds problems for their own batches, and reviews problems of those batches and of the students
 * in them; what they publish is visible to the batch only.
 */
@Tag(name = "Admin - Problems")
@RestController
@RequestMapping("/api/v1/admin/problems")
public class AdminProblemController extends AdminCrudController<Problem> {

    private final NotificationService notifications;
    private final AdminScope scope;
    private final ProblemNumbers numbers;

    public record StatusRequest(@NotNull Problem.Status status, @Size(max = 2000) String note,
                                /* with PUBLISHED: publish for this batch only */ @Size(max = 50) String batchId) {
    }

    public AdminProblemController(MongoTemplate mongo, NotificationService notifications, AdminScope scope,
                                  ProblemNumbers numbers) {
        super(mongo, Problem.class);
        this.notifications = notifications;
        this.scope = scope;
        this.numbers = numbers;
    }

    @Operation(summary = "Approve (PUBLISHED), reject (REJECTED) or archive a problem")
    @PutMapping("/{id}/status")
    public Problem setStatus(@PathVariable String id, @Valid @RequestBody StatusRequest request) {
        Problem problem = require(id);
        boolean changed = problem.getStatus() != request.status();
        if (request.status() == Problem.Status.PUBLISHED) {
            if (request.batchId() != null && !request.batchId().isBlank()) {
                scope.requireBatch(request.batchId());
                problem.setBatchId(request.batchId());
            } else if (problem.getBatchId() == null && !scope.isSuperAdmin()) {
                problem.setBatchId(scope.onlyBatchOf(problem.getAuthorId()));
            }
        }
        problem.setStatus(request.status());
        problem.setReviewNote(request.note());
        numbers.assignIfPublished(problem);
        problem = mongo.save(problem);
        if (changed && problem.getAuthorId() != null
                && (request.status() == Problem.Status.PUBLISHED || request.status() == Problem.Status.REJECTED)) {
            boolean published = request.status() == Problem.Status.PUBLISHED;
            notifications.send(problem.getAuthorId(), NotificationType.REQUEST_DECIDED,
                    (published ? "Problem published: " : "Problem not accepted: ") + problem.getTitle(),
                    request.note() == null ? "Your problem was reviewed." : request.note(), id);
        }
        return problem;
    }

    /** Problems of the administrator's batches, and problems waiting for review that were added by students in them. */
    @Override
    protected Criteria scope() {
        return scope.isSuperAdmin() ? null : new Criteria().orOperator(
                Criteria.where("batchId").in(scope.batchIds()),
                Criteria.where("batchId").is(null).and("status").in(Problem.Status.PENDING_REVIEW, Problem.Status.REJECTED)
                        .and("authorId").in(scope.studentIds()));
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "difficulty", "topics", "authorId", "batchId");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title");
    }

    @Override
    protected void validate(Problem incoming, Problem existing) {
        boolean forEverybody = incoming.getBatchId() == null;
        boolean audienceChanged = existing == null ? forEverybody : forEverybody != (existing.getBatchId() == null);
        if (audienceChanged && !scope.isSuperAdmin()) {
            throw existing == null
                    ? ApiException.badRequest("BATCH_REQUIRED", "Choose the batch this problem is for. Only a super administrator can add problems for everybody")
                    : ApiException.forbidden("SUPER_ADMIN_REQUIRED", "Only a super administrator can change whether a problem is for everybody or for a batch");
        }
        if (!forEverybody) {
            scope.requireBatch(incoming.getBatchId());
        }
        if (existing == null) {
            incoming.setStatus(Problem.Status.PUBLISHED);
            incoming.setAuthorName("Anobyt");
        }
        numbers.assignIfPublished(incoming);
    }

    @Override
    protected void carryOver(Problem existing, Problem incoming) {
        incoming.setStatus(existing.getStatus());
        incoming.setNumber(existing.getNumber());
        incoming.setAuthorId(existing.getAuthorId());
        incoming.setAuthorName(existing.getAuthorName());
        incoming.setReviewNote(existing.getReviewNote());
    }

    @Override
    protected void checkDelete(Problem existing) {
        if (mongo.exists(Query.query(Criteria.where("problemId").is(existing.getId())), ProblemSubmission.class)) {
            throw ApiException.conflict("IN_USE", "Students have attempted this problem. Set status=ARCHIVED instead");
        }
        if (mongo.exists(Query.query(Criteria.where("problemId").is(existing.getId())), "test_questions")) {
            throw ApiException.conflict("IN_USE", "This problem is part of a test. Remove it from the test first, or set status=ARCHIVED");
        }
        mongo.remove(Query.query(Criteria.where("problemId").is(existing.getId())), ProblemMark.class);
    }
}
