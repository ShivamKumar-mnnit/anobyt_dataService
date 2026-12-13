package in.anobyt.dataservice.subscription;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.pricing.PlanFeature;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Plan name, price and features are snapshots taken at checkout. Plan revisions never change them. */
@Getter
@Setter
@Document("subscriptions")
@CompoundIndex(def = "{'userId': 1, 'status': 1, 'endsAt': 1}")
@CompoundIndex(def = "{'status': 1, 'endsAt': 1}")
public class Subscription extends BaseDocument {

    private String userId;
    private String userName;
    private String userEmail;
    private String categoryCode;

    private String planId;
    private String planCode;
    private String planName;
    private int tier;
    private int durationMonths;
    private List<PlanFeature> features = List.of();

    private Type type;
    private Status status;
    /** A renewal bought early is ACTIVE with a start date in the future. */
    private Instant startsAt;
    private Instant endsAt;

    private String paymentOrderId;
    private String couponCode;
    private String currency;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal amountPaid = BigDecimal.ZERO;
    /** Amount paid plus credit carried over from earlier subscriptions; the basis for upgrade credit. */
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal creditValue = BigDecimal.ZERO;

    /** The student cancelled: access stays until endsAt, then the status becomes CANCELLED. */
    private boolean cancelAtPeriodEnd;
    private Instant cancelledAt;
    private String cancelReason;
    private Instant endedAt;

    public enum Type {
        NEW, RENEWAL, UPGRADE, ADMIN_GRANT
    }

    public enum Status {
        PENDING, ACTIVE, EXPIRED, CANCELLED, PAYMENT_FAILED, REFUNDED, SUSPENDED
    }
}
