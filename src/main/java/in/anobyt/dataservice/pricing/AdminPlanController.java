package in.anobyt.dataservice.pricing;

import in.anobyt.dataservice.audit.AuditService;
import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.subscription.Subscription;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Price changes only affect new checkouts: every subscription keeps its own snapshot of price and features. */
@Tag(name = "Admin - Pricing")
@RestController
@RequestMapping("/api/v1/admin/plans")
public class AdminPlanController extends AdminCrudController<Plan> {

    private final AuditService auditService;

    public AdminPlanController(MongoTemplate mongo, AuditService auditService) {
        super(mongo, Plan.class);
        this.auditService = auditService;
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("tier");
    }

    @Override
    protected void carryOver(Plan existing, Plan incoming) {
        incoming.setCode(existing.getCode());
    }

    @Override
    protected void validate(Plan incoming, Plan existing) {
        if (existing != null && (existing.getPrice().compareTo(incoming.getPrice()) != 0
                || existing.getDiscountPercentage().compareTo(incoming.getDiscountPercentage()) != 0)) {
            auditService.record("PLAN_PRICE_CHANGED", Map.of("plan", existing.getCode(),
                    "oldPrice", existing.getPrice().toPlainString(), "newPrice", incoming.getPrice().toPlainString(),
                    "oldDiscount", existing.getDiscountPercentage().toPlainString(),
                    "newDiscount", incoming.getDiscountPercentage().toPlainString()));
        }
    }

    @Override
    protected void checkDelete(Plan existing) {
        if (mongo.exists(Query.query(Criteria.where("planCode").is(existing.getCode())), Subscription.class)) {
            throw ApiException.conflict("IN_USE", "This plan has subscriptions. Set active=false instead");
        }
    }
}
