package in.anobyt.dataservice.content;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.batches.Batch;
import in.anobyt.dataservice.batches.BatchMember;
import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.student.StudentProfile;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * An administrator announces to one of their batches, a super administrator to any batch or to everybody. Both can pick
 * single students with {@code studentIds}: an administrator only members of the batch.
 */
@Tag(name = "Admin - Website content")
@RestController
@RequestMapping("/api/v1/admin/announcements")
public class AdminAnnouncementController extends AdminCrudController<Announcement> {

    private final AdminScope scope;

    public AdminAnnouncementController(MongoTemplate mongo, AdminScope scope) {
        super(mongo, Announcement.class);
        this.scope = scope;
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "batchId");
    }

    @Override
    protected Criteria scope() {
        return scope.isSuperAdmin() ? null : Criteria.where("batchId").in(scope.batchIds());
    }

    @Override
    protected void validate(Announcement incoming, Announcement existing) {
        String batchId = incoming.getBatchId();
        if (batchId == null) {
            if (!scope.isSuperAdmin()) {
                throw ApiException.badRequest("BATCH_REQUIRED", "Choose the batch this announcement is for. Only a super administrator can announce to everybody");
            }
        } else if (scope.isSuperAdmin() ? mongo.findById(batchId, Batch.class) == null : !scope.batchIds().contains(batchId)) {
            throw ApiException.badRequest("UNKNOWN_BATCH", "Batch not found");
        }
        List<String> picked = incoming.getStudentIds();
        if (!picked.isEmpty()) {
            Criteria chosen = Criteria.where("userId").in(picked);
            long known = batchId == null ? mongo.count(Query.query(chosen), StudentProfile.class)
                    : mongo.count(Query.query(chosen.and("batchId").is(batchId)), BatchMember.class);
            if (known != picked.size()) {
                throw ApiException.badRequest("UNKNOWN_STUDENT", batchId == null ? "A chosen student does not exist"
                        : "A chosen student is not in this batch");
            }
        }
        if (batchId != null || !picked.isEmpty()) {
            incoming.setCategoryCodes(List.of());
        }
    }
}
