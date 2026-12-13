package in.anobyt.dataservice.pricing;

import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.payment.PaymentOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final MongoTemplate mongo;

    public record Applied(String code, BigDecimal discount) {
        static final Applied NONE = new Applied(null, BigDecimal.ZERO);
    }

    /** Validates the coupon for this user, plan and amount. Redemptions are counted on paid orders only. */
    public Applied apply(String rawCode, String userId, String planCode, BigDecimal amount) {
        if (rawCode == null || rawCode.isBlank()) {
            return Applied.NONE;
        }
        String code = rawCode.strip().toUpperCase(Locale.ROOT);
        Coupon coupon = mongo.findOne(Query.query(Criteria.where("code").is(code)), Coupon.class);
        Instant now = Instant.now();
        if (coupon == null || !coupon.isActive()
                || (coupon.getValidFrom() != null && now.isBefore(coupon.getValidFrom()))
                || (coupon.getValidUntil() != null && now.isAfter(coupon.getValidUntil()))) {
            throw ApiException.badRequest("COUPON_INVALID", "This coupon is invalid or has expired");
        }
        if (coupon.getPlanCodes() != null && !coupon.getPlanCodes().isEmpty() && !coupon.getPlanCodes().contains(planCode)) {
            throw ApiException.badRequest("COUPON_NOT_APPLICABLE", "This coupon does not apply to the selected plan");
        }
        if (coupon.getMinAmount() != null && amount.compareTo(coupon.getMinAmount()) < 0) {
            throw ApiException.badRequest("COUPON_MIN_AMOUNT",
                    "This coupon needs a minimum order of " + coupon.getMinAmount().toPlainString());
        }
        Criteria paid = Criteria.where("couponCode").is(code).and("status").is(PaymentOrder.Status.PAID);
        if (coupon.getMaxRedemptions() != null
                && mongo.count(Query.query(paid), PaymentOrder.class) >= coupon.getMaxRedemptions()) {
            throw ApiException.badRequest("COUPON_EXHAUSTED", "This coupon has been fully redeemed");
        }
        if (coupon.getMaxPerUser() != null && mongo.count(Query.query(Criteria.where("couponCode").is(code)
                .and("status").is(PaymentOrder.Status.PAID).and("userId").is(userId)), PaymentOrder.class) >= coupon.getMaxPerUser()) {
            throw ApiException.badRequest("COUPON_ALREADY_USED", "You have already used this coupon");
        }
        return new Applied(code, discount(coupon, amount));
    }

    static BigDecimal discount(Coupon coupon, BigDecimal amount) {
        BigDecimal discount = coupon.getType() == Coupon.Type.PERCENT
                ? amount.multiply(coupon.getValue()).movePointLeft(2)
                : coupon.getValue();
        if (coupon.getMaxDiscount() != null) {
            discount = discount.min(coupon.getMaxDiscount());
        }
        return discount.min(amount).setScale(2, RoundingMode.HALF_UP);
    }
}
