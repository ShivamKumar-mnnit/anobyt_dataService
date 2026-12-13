package in.anobyt.dataservice.entitlement;

import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Entitlements")
@RestController
@RequestMapping("/api/v1/entitlements")
@RequiredArgsConstructor
public class EntitlementController {

    private final EntitlementService service;

    @Operation(summary = "Everything the current subscription allows, with usage")
    @GetMapping("/me")
    public List<EntitlementView> mine(AuthUser user) {
        return service.list(user.id());
    }

    @Operation(summary = "Check one feature. Always 200; look at 'allowed' and 'reason'")
    @GetMapping("/check/{feature}")
    public EntitlementView check(AuthUser user, @PathVariable String feature) {
        return service.check(user.id(), feature);
    }

    @Operation(summary = "Usage of metered features in the current period")
    @GetMapping("/usage")
    public List<EntitlementView> usage(AuthUser user) {
        return service.list(user.id()).stream().filter(e -> e.limit() != null).toList();
    }
}
