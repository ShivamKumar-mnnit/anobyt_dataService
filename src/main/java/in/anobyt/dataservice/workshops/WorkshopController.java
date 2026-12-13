package in.anobyt.dataservice.workshops;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Workshops")
@RestController
@RequestMapping("/api/v1/workshops")
@RequiredArgsConstructor
public class WorkshopController {

    private final WorkshopService service;

    @GetMapping
    public PageResponse<WorkshopService.WorkshopView> list(AuthUser user, @RequestParam(required = false) String category,
                                                           @RequestParam(defaultValue = "false") boolean past,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return service.list(user.id(), category, past, page, size);
    }

    @GetMapping("/my-workshops")
    public List<WorkshopService.WorkshopView> mine(AuthUser user) {
        return service.mine(user.id());
    }

    @GetMapping("/{id}")
    public WorkshopService.WorkshopView get(AuthUser user, @PathVariable String id) {
        return service.get(user.id(), id);
    }

    @PostMapping("/{id}/register")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkshopService.WorkshopView register(AuthUser user, @PathVariable String id) {
        return service.register(user, id);
    }

    @DeleteMapping("/{id}/register")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unregister(AuthUser user, @PathVariable String id) {
        service.unregister(user.id(), id);
    }
}
