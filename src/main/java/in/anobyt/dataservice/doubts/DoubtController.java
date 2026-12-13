package in.anobyt.dataservice.doubts;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.mentors.MentorAssignment;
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

@Tag(name = "Doubts")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DoubtController {

    private final DoubtService service;

    @PostMapping("/doubts")
    @ResponseStatus(HttpStatus.CREATED)
    public Doubt submit(AuthUser user, @Valid @RequestBody DoubtService.DoubtRequest request) {
        return service.submit(user, request);
    }

    @GetMapping("/doubts/my-doubts")
    public PageResponse<Doubt> mine(AuthUser user, @RequestParam(required = false) Doubt.Status status,
                                    @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.mine(user.id(), status, page, size);
    }

    @GetMapping("/doubts/{id}")
    public Doubt get(AuthUser user, @PathVariable String id) {
        return service.get(user.id(), id);
    }

    @PostMapping("/doubts/{id}/replies")
    public Doubt reply(AuthUser user, @PathVariable String id, @Valid @RequestBody DoubtService.ReplyRequest request) {
        return service.replyByStudent(user, id, request);
    }

    @PostMapping("/doubts/{id}/resolve")
    public Doubt resolve(AuthUser user, @PathVariable String id, @Valid @RequestBody(required = false) DoubtService.ResolveRequest request) {
        return service.resolve(user.id(), id, request);
    }

    @Tag(name = "Mentor workspace")
    @GetMapping("/mentor/doubts")
    public PageResponse<Doubt> forMentor(AuthUser user, @RequestParam(required = false) Doubt.Status status,
                                         @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.forMentor(user, status, page, size);
    }

    @Tag(name = "Mentor workspace")
    @PostMapping("/mentor/doubts/{id}/replies")
    public Doubt answer(AuthUser user, @PathVariable String id, @Valid @RequestBody DoubtService.ReplyRequest request) {
        return service.replyByMentor(user, id, request);
    }

    @Tag(name = "Admin - Doubts and career reviews")
    @GetMapping("/admin/doubts")
    public PageResponse<Doubt> all(@RequestParam(required = false) Doubt.Status status,
                                   @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.all(status, page, size);
    }

    @Tag(name = "Admin - Doubts and career reviews")
    @PutMapping("/admin/doubts/{id}/mentor")
    public Doubt assign(@PathVariable String id, @Valid @RequestBody MentorAssignment request) {
        return service.assign(id, request.mentorId());
    }
}
