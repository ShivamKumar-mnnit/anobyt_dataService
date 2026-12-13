package in.anobyt.dataservice.pricing;

import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Document("coupons")
public class Coupon extends BaseDocument {

    @NotBlank
    @Pattern(regexp = "[A-Z0-9_-]{3,30}", message = "must be 3-30 upper-case letters, digits, - or _")
    @Indexed(unique = true)
    private String code;
    private String description;
    @NotNull
    private Type type;
    /** Percentage (1-100) or a fixed amount in rupees. */
    @NotNull
    @DecimalMin("0.01")
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal value;
    /** Upper bound for percentage coupons. */
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal maxDiscount;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal minAmount;
    /** Empty = all plans. */
    private List<String> planCodes = List.of();
    private Instant validFrom;
    private Instant validUntil;
    /** Total paid orders that may use the coupon. Null = unlimited. */
    @Min(1)
    private Integer maxRedemptions;
    @Min(1)
    private Integer maxPerUser = 1;
    private boolean active = true;

    public enum Type {
        PERCENT, FLAT
    }
}
