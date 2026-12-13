package in.anobyt.dataservice.government;

import in.anobyt.dataservice.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Admin - Government jobs and results")
@RestController
@RequestMapping("/api/v1/admin/government")
@RequiredArgsConstructor
public class AdminGovernmentController {

    private final GovernmentImportService importer;
    private final MongoTemplate mongo;

    public record SourceSwitch(@NotNull Boolean enabled) {
    }

    @Operation(summary = "Run the importer now (super admin)")
    @PostMapping("/import")
    public GovernmentImport run() {
        return importer.run(GovernmentImport.Trigger.ADMIN);
    }

    @GetMapping("/imports")
    public PageResponse<GovernmentImport> imports(@RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return PageResponse.find(mongo, new Query(), GovernmentImport.class, page, size,
                Sort.by(Sort.Direction.DESC, "startedAt"));
    }

    @GetMapping("/sources")
    public List<GovernmentSource> sources() {
        return importer.sources();
    }

    @Operation(summary = "Switch a source on or off (super admin)")
    @PutMapping("/sources/{id}")
    public GovernmentSource setEnabled(@PathVariable String id, @Valid @RequestBody SourceSwitch body) {
        return importer.setEnabled(id, body.enabled());
    }
}
