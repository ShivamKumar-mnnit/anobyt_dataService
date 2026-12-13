package in.anobyt.dataservice.pricing;

import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.exception.ApiException;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Tag(name = "Admin - Pricing")
@RestController
@RequestMapping("/api/v1/admin/coupons")
public class AdminCouponController extends AdminCrudController<Coupon> {

    public AdminCouponController(MongoTemplate mongo) {
        super(mongo, Coupon.class);
    }

    @Override
    protected Set<String> filters() {
        return Set.of("active", "type");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("code", "description");
    }

    @Override
    protected void validate(Coupon incoming, Coupon existing) {
        if (incoming.getType() == Coupon.Type.PERCENT && incoming.getValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw ApiException.badRequest("INVALID_PERCENTAGE", "A percentage coupon cannot exceed 100");
        }
        if (incoming.getValidFrom() != null && incoming.getValidUntil() != null
                && !incoming.getValidFrom().isBefore(incoming.getValidUntil())) {
            throw ApiException.badRequest("INVALID_VALIDITY", "validFrom must be before validUntil");
        }
    }

    @Override
    protected void carryOver(Coupon existing, Coupon incoming) {
        incoming.setCode(existing.getCode()); // paid orders refer to it
    }
}
