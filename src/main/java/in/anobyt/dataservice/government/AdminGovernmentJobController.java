package in.anobyt.dataservice.government;

import in.anobyt.dataservice.common.AdminCrudController;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@Tag(name = "Admin - Government jobs and results")
@RestController
@RequestMapping("/api/v1/admin/government/jobs")
public class AdminGovernmentJobController extends AdminCrudController<GovernmentJob> {

    public AdminGovernmentJobController(MongoTemplate mongo) {
        super(mongo, GovernmentJob.class);
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "sourceId", "examCategory", "managedByAdmin");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title", "organization", "examinationName");
    }

    @Override
    protected Sort defaultSort() {
        return GovernmentService.NEWEST;
    }

    @Override
    protected void validate(GovernmentJob incoming, GovernmentJob existing) {
        AdminRecords.prepare(incoming, existing);
        incoming.setApplicationUrl(AdminRecords.link("applicationUrl", incoming.getApplicationUrl()));
    }
}
