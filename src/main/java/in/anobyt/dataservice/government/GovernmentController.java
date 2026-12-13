package in.anobyt.dataservice.government;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.government.GovernmentService.Filter;
import in.anobyt.dataservice.government.GovernmentView.ApplicationStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "Government jobs and results")
@RestController
@RequestMapping("/api/v1/government")
@RequiredArgsConstructor
public class GovernmentController {

    private final GovernmentService government;
    private final GovernmentImportService importer;
    private final AppProperties props;

    public record Destination(String url) {
    }

    @GetMapping("/jobs")
    public PageResponse<GovernmentView> jobs(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size,
                                             @RequestParam(required = false) String q,
                                             @RequestParam(required = false) String organization,
                                             @RequestParam(required = false) String examCategory,
                                             @RequestParam(required = false) String state,
                                             @RequestParam(required = false) String qualification,
                                             @RequestParam(required = false) String jobType,
                                             @RequestParam(required = false) ApplicationStatus applicationStatus,
                                             @RequestParam(required = false) LocalDate publishedFrom,
                                             @RequestParam(required = false) LocalDate publishedTo) {
        return government.jobs(new Filter(q, organization, examCategory, state, qualification, jobType,
                applicationStatus, publishedFrom, publishedTo), page, size);
    }

    @GetMapping("/results")
    public PageResponse<GovernmentView> results(@RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size,
                                                @RequestParam(required = false) String q,
                                                @RequestParam(required = false) String organization,
                                                @RequestParam(required = false) String examCategory,
                                                @RequestParam(required = false) String state,
                                                @RequestParam(required = false) LocalDate publishedFrom,
                                                @RequestParam(required = false) LocalDate publishedTo) {
        return government.results(new Filter(q, organization, examCategory, state, null, null, null,
                publishedFrom, publishedTo), page, size);
    }

    @GetMapping("/jobs/latest")
    public List<GovernmentView> latestJobs() {
        return government.latestJobs();
    }

    @GetMapping("/results/latest")
    public List<GovernmentView> latestResults() {
        return government.latestResults();
    }

    @Operation(summary = "Jobs and results published in the last 72 hours")
    @GetMapping("/latest-updates")
    public List<GovernmentView> latestUpdates() {
        return government.latestUpdates();
    }

    @GetMapping("/jobs/{id}")
    public GovernmentView job(@PathVariable String id) {
        return government.job(id);
    }

    @GetMapping("/results/{id}")
    public GovernmentView result(@PathVariable String id) {
        return government.result(id);
    }

    @Operation(summary = "Official application link (signed-in users)")
    @GetMapping("/jobs/{id}/apply")
    public Destination apply(@PathVariable String id) {
        return new Destination(government.applicationUrl(id));
    }

    @Operation(summary = "Official result link (signed-in users)")
    @GetMapping("/results/{id}/official-link")
    public Destination officialLink(@PathVariable String id) {
        return new Destination(government.resultUrl(id));
    }

    @Operation(summary = "Run the importer now with the import key instead of a super admin token")
    @PostMapping("/import")
    public GovernmentImport runImport(@RequestHeader(name = "X-Import-Key", required = false) String key) {
        String expected = props.government().importKey();
        if (expected == null || expected.isBlank() || key == null || !MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), key.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_IMPORT_KEY",
                    "A valid X-Import-Key header is required");
        }
        return importer.run(GovernmentImport.Trigger.IMPORT_KEY);
    }
}
