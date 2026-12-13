package in.anobyt.dataservice.problems;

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

/** Problems created here are published at once. */
@Tag(name = "Admin - Problems")
@RestController
@RequestMapping("/api/v1/admin/problems")
public class AdminProblemController extends AdminCrudController<Problem> {

    private final NotificationService notifications;

    public record StatusRequest(@NotNull Problem.Status status, @Size(max = 2000) String note) {
    }

    public AdminProblemController(MongoTemplate mongo, NotificationService notifications) {
        super(mongo, Problem.class);
        this.notifications = notifications;
    }

    @Operation(summary = "Approve (PUBLISHED), reject (REJECTED) or archive a problem")
    @PutMapping("/{id}/status")
    public Problem setStatus(@PathVariable String id, @Valid @RequestBody StatusRequest request) {
        Problem problem = require(id);
        boolean changed = problem.getStatus() != request.status();
        problem.setStatus(request.status());
        problem.setReviewNote(request.note());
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

    @Override
    protected Set<String> filters() {
        return Set.of("status", "difficulty", "topics", "authorId");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title");
    }

    @Override
    protected void validate(Problem incoming, Problem existing) {
        if (existing == null) {
            incoming.setStatus(Problem.Status.PUBLISHED);
            incoming.setAuthorName("Anobyt");
        }
    }

    @Override
    protected void carryOver(Problem existing, Problem incoming) {
        incoming.setStatus(existing.getStatus());
        incoming.setAuthorId(existing.getAuthorId());
        incoming.setAuthorName(existing.getAuthorName());
        incoming.setReviewNote(existing.getReviewNote());
    }

    @Override
    protected void checkDelete(Problem existing) {
        if (mongo.exists(Query.query(Criteria.where("problemId").is(existing.getId())), ProblemSubmission.class)) {
            throw ApiException.conflict("IN_USE", "Students have attempted this problem. Set status=ARCHIVED instead");
        }
    }
}
