package in.anobyt.dataservice.mcqs;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.problems.Problem;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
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

@Tag(name = "MCQs")
@RestController
@RequestMapping("/api/v1/mcqs")
@RequiredArgsConstructor
public class McqController {

    private final McqService service;

    @GetMapping
    public PageResponse<McqService.McqView> list(AuthUser user, @RequestParam(required = false) Problem.Difficulty difficulty,
                                                 @RequestParam(required = false) String topic, @RequestParam(required = false) String q,
                                                 @RequestParam(required = false) String batchId,
                                                 @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(user.id(), difficulty, topic, q, batchId, page, size);
    }

    @GetMapping("/{id}")
    public McqService.McqView get(AuthUser user, @PathVariable String id) {
        return service.get(user.id(), id);
    }

    @Operation(summary = "Answer a question. The result is in the response; nothing has to be polled")
    @PostMapping("/{id}/answer")
    public McqService.AnswerResult answer(AuthUser user, @PathVariable String id, @Valid @RequestBody McqService.AnswerRequest request) {
        return service.answer(user.id(), id, request.options());
    }

    @Operation(summary = "Add a question. It is visible to others after an administrator approved it")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mcq add(AuthUser user, @Valid @RequestBody Mcq mcq) {
        return service.add(user, mcq);
    }

    @GetMapping("/my-mcqs")
    public PageResponse<Mcq> added(AuthUser user, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.added(user.id(), page, size);
    }

    @PutMapping("/{id}")
    public Mcq update(AuthUser user, @PathVariable String id, @Valid @RequestBody Mcq mcq) {
        return service.updateOwn(user.id(), id, mcq);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(AuthUser user, @PathVariable String id) {
        service.deleteOwn(user.id(), id);
    }
}
