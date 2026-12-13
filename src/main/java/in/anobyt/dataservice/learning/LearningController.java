package in.anobyt.dataservice.learning;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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

@Tag(name = "Learning")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class LearningController {

    private final LearningService service;

    public record TaskUpdate(boolean completed) {
    }

    @GetMapping("/programs")
    public List<Program> programs(@RequestParam(required = false) String category) {
        return service.programs(category);
    }

    @GetMapping("/programs/{programId}/courses")
    public List<Course> courses(@PathVariable String programId) {
        return service.courses(programId);
    }

    @GetMapping("/resources")
    public PageResponse<LearningService.ResourceView> resources(AuthUser user, @RequestParam(required = false) String category,
                                                                @RequestParam(required = false) String courseId,
                                                                @RequestParam(required = false) String subject,
                                                                @RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "20") int size) {
        return service.resources(user.id(), category, courseId, subject, page, size);
    }

    @GetMapping("/resources/{id}")
    public LearningService.ResourceView resource(AuthUser user, @PathVariable String id) {
        return service.resource(user.id(), id);
    }

    @PostMapping("/resources/{id}/complete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void complete(AuthUser user, @PathVariable String id) {
        service.complete(user.id(), id);
    }

    @GetMapping("/study-plans")
    public List<StudyPlan> plans(AuthUser user) {
        return service.studyPlans(user.id());
    }

    @PostMapping("/study-plans")
    @ResponseStatus(HttpStatus.CREATED)
    public StudyPlan createPlan(AuthUser user, @Valid @RequestBody LearningService.StudyPlanRequest request) {
        return service.createOwnPlan(user.id(), request);
    }

    @PutMapping("/study-plans/{planId}/tasks/{taskId}")
    public StudyPlan updateTask(AuthUser user, @PathVariable String planId, @PathVariable String taskId, @RequestBody TaskUpdate update) {
        return service.setTaskCompleted(user.id(), planId, taskId, update.completed());
    }

    @DeleteMapping("/study-plans/{planId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlan(AuthUser user, @PathVariable String planId) {
        service.deletePlan(user.id(), planId);
    }

    @Tag(name = "Mentor workspace")
    @PostMapping("/mentor/students/{userId}/study-plans")
    @ResponseStatus(HttpStatus.CREATED)
    public StudyPlan assignByMentor(AuthUser user, @PathVariable String userId, @Valid @RequestBody LearningService.StudyPlanRequest request) {
        return service.assignPlan(user.id(), userId, request);
    }

    @Tag(name = "Admin - Students")
    @PostMapping("/admin/students/{userId}/study-plans")
    @ResponseStatus(HttpStatus.CREATED)
    public StudyPlan assignByAdmin(AuthUser user, @PathVariable String userId, @Valid @RequestBody LearningService.StudyPlanRequest request) {
        return service.assignPlan(user.id(), userId, request);
    }
}
