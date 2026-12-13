package in.anobyt.dataservice.payment;

import com.fasterxml.jackson.annotation.JsonIgnore;
import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;

/** One thing to be paid. {@code purpose} + {@code referenceId} say what for, without this module knowing details. */
@Getter
@Setter
@Document("payment_orders")
@CompoundIndex(def = "{'provider': 1, 'providerOrderId': 1}", unique = true,
        partialFilter = "{'providerOrderId': {'$exists': true}}")
@CompoundIndex(def = "{'userId': 1, 'createdAt': -1}")
@CompoundIndex(def = "{'couponCode': 1, 'status': 1}")
public class PaymentOrder extends BaseDocument {

    private String userId;
    private String customerName;
    private String customerEmail;
    private String purpose;
    private String referenceId;
    private String description;

    private String provider;
    private String providerOrderId;
    private String providerPaymentId;
    private Status status;

    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal listAmount;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal discountAmount;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal creditAmount;
    private String couponCode;
    /** What the customer has to pay. */
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal amount;
    private String currency;

    private Instant expiresAt;
    @Indexed
    private Instant paidAt;
    private Instant refundedAt;
    private String failureReason;
    /** Set once the buyer received what was paid for. A job retries paid orders without it. */
    @JsonIgnore
    private Instant fulfilledAt;

    public enum Status {
        CREATED, PAID, FAILED, REFUNDING, REFUNDED
    }
}
