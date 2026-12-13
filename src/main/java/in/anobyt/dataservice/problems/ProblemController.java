package in.anobyt.dataservice.problems;

import in.anobyt.dataservice.common.PageResponse;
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

@Tag(name = "Problems")
@RestController
@RequestMapping("/api/v1/problems")
@RequiredArgsConstructor
public class ProblemController {

    private final ProblemService service;

    @GetMapping
    public PageResponse<ProblemService.ProblemSummary> list(AuthUser user, @RequestParam(required = false) Problem.Difficulty difficulty,
                                                            @RequestParam(required = false) String topic, @RequestParam(required = false) String q,
                                                            @RequestParam(required = false) Boolean bookmarked,
                                                            @RequestParam(required = false) String batchId,
                                                            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(user.id(), difficulty, topic, q, bookmarked, batchId, page, size);
    }

    @GetMapping("/{id}")
    public ProblemService.ProblemView get(AuthUser user, @PathVariable String id) {
        return service.get(user.id(), id);
    }

    @Operation(summary = "Add a problem. It is visible to others after an administrator approved it")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Problem add(AuthUser user, @Valid @RequestBody Problem problem) {
        return service.add(user, problem);
    }

    @GetMapping("/my-problems")
    public PageResponse<Problem> added(AuthUser user, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.added(user.id(), page, size);
    }

    @PutMapping("/{id}")
    public Problem update(AuthUser user, @PathVariable String id, @Valid @RequestBody Problem problem) {
        return service.updateOwn(user.id(), id, problem);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(AuthUser user, @PathVariable String id) {
        service.deleteOwn(user.id(), id);
    }

    @Operation(summary = "Bookmark a problem")
    @PutMapping("/{id}/bookmark")
    public ProblemService.MarkView addBookmark(AuthUser user, @PathVariable String id) {
        return service.setBookmark(user.id(), id, true);
    }

    @Operation(summary = "Remove the bookmark")
    @DeleteMapping("/{id}/bookmark")
    public ProblemService.MarkView removeBookmark(AuthUser user, @PathVariable String id) {
        return service.setBookmark(user.id(), id, false);
    }

    @Operation(summary = "Save the private note")
    @PutMapping("/{id}/note")
    public ProblemService.MarkView saveNote(AuthUser user, @PathVariable String id, @Valid @RequestBody ProblemService.NoteRequest request) {
        return service.setNote(user.id(), id, request.note());
    }

    @Operation(summary = "Delete the private note")
    @DeleteMapping("/{id}/note")
    public ProblemService.MarkView deleteNote(AuthUser user, @PathVariable String id) {
        return service.setNote(user.id(), id, null);
    }

    @Operation(summary = "Tick a problem as done, for example after solving it on LeetCode")
    @PutMapping("/{id}/done")
    public ProblemService.MarkView markDone(AuthUser user, @PathVariable String id) {
        return service.setDone(user.id(), id, true);
    }

    @Operation(summary = "Remove the tick. Problems accepted by the judge stay done")
    @DeleteMapping("/{id}/done")
    public ProblemService.MarkView unmarkDone(AuthUser user, @PathVariable String id) {
        return service.setDone(user.id(), id, false);
    }

    @Operation(summary = "Submit a solution. Poll the returned submission until its status is DONE")
    @PostMapping("/{id}/submit")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ProblemSubmission submit(AuthUser user, @PathVariable String id, @Valid @RequestBody ProblemService.SubmitRequest request) {
        return service.submit(user, id, request);
    }

    @GetMapping("/submissions")
    public PageResponse<ProblemSubmission> submissions(AuthUser user, @RequestParam(required = false) String problemId,
                                                       @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.submissions(user.id(), problemId, page, size);
    }

    @GetMapping("/submissions/{id}")
    public ProblemSubmission submission(AuthUser user, @PathVariable String id) {
        return service.submission(user.id(), id);
    }

    @GetMapping("/stats")
    public ProblemService.ProblemStats stats(AuthUser user) {
        return service.stats(user.id());
    }
}
