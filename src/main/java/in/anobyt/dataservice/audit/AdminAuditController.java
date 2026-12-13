package in.anobyt.dataservice.audit;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.common.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin - Audit log")
@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@RequiredArgsConstructor
public class AdminAuditController {

    private final MongoTemplate mongo;
    private final AdminScope scope;

    @GetMapping
    public PageResponse<AuditLog> list(@RequestParam(required = false) String actorId,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        Query query = new Query();
        if (!scope.isSuperAdmin()) {
            actorId = scope.userId(); // administrators see their own actions
        }
        if (actorId != null) {
            query.addCriteria(Criteria.where("actorId").is(actorId));
        }
        return PageResponse.find(mongo, query, AuditLog.class, page, size, Sort.by(Sort.Direction.DESC, "at"));
    }
}
