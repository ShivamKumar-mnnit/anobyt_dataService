package in.anobyt.dataservice.projects;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Projects")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService service;

    public record MilestoneUpdate(boolean completed) {
    }

    @GetMapping("/projects")
    public PageResponse<ProjectService.ProjectView> list(AuthUser user, @RequestParam(required = false) String category,
                                                         @RequestParam(required = false) Project.Difficulty difficulty,
                                                         @RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "20") int size) {
        return service.list(user.id(), category, difficulty, page, size);
    }

    @GetMapping("/projects/my-projects")
    public List<ProjectAssignment> mine(AuthUser user) {
        return service.myProjects(user.id());
    }

    @GetMapping("/projects/{id}")
    public ProjectService.ProjectView get(AuthUser user, @PathVariable String id) {
        return service.get(user.id(), id);
    }

    @GetMapping("/projects/{id}/my-work")
    public ProjectService.AssignmentDetails myWork(AuthUser user, @PathVariable String id) {
        return service.myProject(user.id(), id);
    }

    @PostMapping("/projects/{id}/enroll")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectAssignment enroll(AuthUser user, @PathVariable String id) {
        return service.enroll(user, id);
    }

    @PutMapping("/projects/{id}/milestones/{key}")
    public ProjectAssignment milestone(AuthUser user, @PathVariable String id, @PathVariable String key, @RequestBody MilestoneUpdate update) {
        return service.setMilestone(user.id(), id, key, update.completed());
    }

    @PostMapping("/projects/{id}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectSubmission submit(AuthUser user, @PathVariable String id, @Valid @RequestBody ProjectService.SubmitRequest request) {
        return service.submit(user.id(), id, request);
    }

    @Tag(name = "Mentor workspace")
    @GetMapping("/mentor/projects")
    public PageResponse<ProjectAssignment> forMentor(AuthUser user, @RequestParam(required = false) ProjectAssignment.Status status,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return service.forMentor(user, status, page, size);
    }

    @Tag(name = "Mentor workspace")
    @GetMapping("/mentor/projects/{assignmentId}")
    public ProjectService.AssignmentDetails detailsForMentor(AuthUser user, @PathVariable String assignmentId) {
        return service.detailsForMentor(user, assignmentId);
    }

    @Tag(name = "Mentor workspace")
    @PostMapping("/mentor/projects/{assignmentId}/review")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectReview review(AuthUser user, @PathVariable String assignmentId, @Valid @RequestBody ProjectService.ReviewRequest request) {
        return service.review(user, assignmentId, request);
    }
}
