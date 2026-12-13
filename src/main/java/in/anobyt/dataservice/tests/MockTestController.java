package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.tests.TestDtos.AnswersRequest;
import in.anobyt.dataservice.tests.TestDtos.AttemptView;
import in.anobyt.dataservice.tests.TestDtos.ResultView;
import in.anobyt.dataservice.tests.TestDtos.TestSummary;
import io.swagger.v3.oas.annotations.Operation;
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

@Tag(name = "Mock tests")
@RestController
@RequestMapping("/api/v1/tests")
@RequiredArgsConstructor
public class MockTestController {

    private final MockTestService service;

    @GetMapping
    public PageResponse<TestSummary> list(AuthUser user, @RequestParam(required = false) String category,
                                          @RequestParam(required = false) String subject,
                                          @RequestParam(required = false) MockTest.Type type,
                                          @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(user.id(), category, subject, type, page, size);
    }

    @GetMapping("/{id}")
    public TestSummary get(AuthUser user, @PathVariable String id) {
        return service.get(user.id(), id);
    }

    @Operation(summary = "Start the test, or resume the running attempt")
    @PostMapping("/{id}/attempts")
    public AttemptView start(AuthUser user, @PathVariable String id) {
        return service.start(user.id(), id);
    }

    @GetMapping("/attempts/{id}")
    public AttemptView attempt(AuthUser user, @PathVariable String id) {
        return service.attempt(user.id(), id);
    }

    @Operation(summary = "Autosave: replaces all saved answers")
    @PutMapping("/attempts/{id}/answers")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void save(AuthUser user, @PathVariable String id, @Valid @RequestBody AnswersRequest request) {
        service.saveAnswers(user.id(), id, request.answers());
    }

    @PostMapping("/attempts/{id}/submit")
    public ResultView submit(AuthUser user, @PathVariable String id, @Valid @RequestBody AnswersRequest request) {
        return service.submit(user.id(), id, request.answers());
    }

    @GetMapping("/results")
    public PageResponse<TestResult> results(AuthUser user, @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return service.results(user.id(), page, size);
    }

    @Operation(summary = "Result with rank and solutions. Accepts the result id or the attempt id")
    @GetMapping("/results/{id}")
    public ResultView result(AuthUser user, @PathVariable String id) {
        return service.result(user.id(), id);
    }
}
