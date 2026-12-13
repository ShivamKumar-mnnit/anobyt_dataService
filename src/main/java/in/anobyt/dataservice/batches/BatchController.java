package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Batches")
@RestController
@RequestMapping("/api/v1/batches")
@RequiredArgsConstructor
public class BatchController {

    private final BatchService service;

    @GetMapping
    public PageResponse<BatchService.BatchView> open(AuthUser user, @RequestParam(required = false) String category,
                                                     @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.open(user.id(), category, page, size);
    }

    @GetMapping("/my-batches")
    public List<BatchService.BatchView> mine(AuthUser user) {
        return service.mine(user.id());
    }

    @GetMapping("/{id}")
    public BatchService.BatchView get(AuthUser user, @PathVariable String id) {
        return service.get(user.id(), id);
    }

    @Operation(summary = "The batch behind a join link")
    @GetMapping("/join/{code}")
    public BatchService.BatchView byCode(AuthUser user, @PathVariable String code) {
        return service.byCode(user.id(), code);
    }

    @Operation(summary = "Join with the link of an administrator. Also possible while the batch is CLOSED")
    @PostMapping("/join/{code}")
    public BatchService.BatchView joinByCode(AuthUser user, @PathVariable String code) {
        return service.joinByCode(user, code);
    }

    @PostMapping("/{id}/join")
    public BatchService.BatchView join(AuthUser user, @PathVariable String id) {
        return service.join(user.id(), user.name(), user.email(), id);
    }

    @PostMapping("/{id}/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(AuthUser user, @PathVariable String id) {
        service.leave(user.id(), id);
    }
}
