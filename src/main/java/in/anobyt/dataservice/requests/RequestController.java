package in.anobyt.dataservice.requests;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Requests")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RequestController {

    private final RequestService service;
    private final AdminScope scope;

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public UserRequest create(AuthUser user, @Valid @RequestBody RequestService.CreateRequest request) {
        return service.create(user, request);
    }

    @GetMapping("/requests/my-requests")
    public PageResponse<UserRequest> mine(AuthUser user, @RequestParam(required = false) UserRequest.Status status,
                                          @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(user.id(), null, status, null, page, size);
    }

    @GetMapping("/requests/{id}")
    public UserRequest get(AuthUser user, @PathVariable String id) {
        return service.getOwn(user.id(), id);
    }

    @PostMapping("/requests/{id}/withdraw")
    public UserRequest withdraw(AuthUser user, @PathVariable String id) {
        return service.withdraw(user.id(), id);
    }

    @Tag(name = "Admin - Requests and batches")
    @GetMapping("/admin/requests")
    public PageResponse<UserRequest> all(@RequestParam(required = false) UserRequest.Status status,
                                         @RequestParam(required = false) UserRequest.Type type,
                                         @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(null, scope, status, type, page, size);
    }

    @Tag(name = "Admin - Requests and batches")
    @Operation(summary = "SUPER_ADMIN only")
    @PostMapping("/admin/requests/{id}/approve")
    public UserRequest approve(AuthUser user, JwtAuthenticationToken token, @PathVariable String id, @Valid @RequestBody(required = false) RequestService.Decision decision) {
        return service.approve(user, token.getToken().getTokenValue(), id, decision);
    }

    @Tag(name = "Admin - Requests and batches")
    @Operation(summary = "SUPER_ADMIN only")
    @PostMapping("/admin/requests/{id}/reject")
    public UserRequest reject(AuthUser user, @PathVariable String id, @Valid @RequestBody(required = false) RequestService.Decision decision) {
        return service.reject(user, id, decision);
    }
}
