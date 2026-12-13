package in.anobyt.dataservice.pricing;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Pricing and categories")
@SecurityRequirements
@RestController
@RequestMapping("/api/v1/plans")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;

    @GetMapping
    public List<PlanViews.PlanView> list() {
        return planService.activePlans();
    }

    @Operation(summary = "Feature comparison matrix, optionally tailored to a student category")
    @GetMapping("/compare")
    public PlanViews.Comparison compare(@RequestParam(required = false) String category) {
        return planService.compare(category);
    }

    @GetMapping("/{idOrCode}")
    public PlanViews.PlanView get(@PathVariable String idOrCode) {
        return PlanViews.PlanView.of(planService.requireActive(idOrCode));
    }

    @GetMapping("/{idOrCode}/features")
    public List<PlanViews.FeatureView> features(@PathVariable String idOrCode,
                                                @RequestParam(required = false) String category) {
        return planService.features(idOrCode, category);
    }
}
