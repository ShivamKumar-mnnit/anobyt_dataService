package in.anobyt.dataservice.pricing;

import com.fasterxml.jackson.annotation.JsonIgnore;
import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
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
import java.math.RoundingMode;
import java.util.List;

@Getter
@Setter
@Document("plans")
public class Plan extends BaseDocument {

    @NotBlank
    @Pattern(regexp = "[A-Z0-9_]{2,40}", message = "must be upper-case letters, digits and underscores")
    @Indexed(unique = true)
    private String code;
    @NotBlank
    private String name;
    private String tagline;
    private String description;
    @Min(1)
    @Max(60)
    private int durationMonths;
    /** In rupees. 0 means "not priced yet": the plan is shown but cannot be bought. */
    @NotNull
    @DecimalMin("0")
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal price = BigDecimal.ZERO;
    @NotBlank
    @Pattern(regexp = "[A-Z]{3}")
    private String currency = "INR";
    @NotNull
    @DecimalMin("0")
    @DecimalMax("100")
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal discountPercentage = BigDecimal.ZERO;
    /** Upgrades are only possible to a higher tier. */
    @Min(1)
    private int tier;
    private boolean highlighted;
    private boolean active = true;
    /** Marketing bullet points. What a plan actually allows is defined by its plan features. */
    private List<String> benefits = List.of();

    @JsonIgnore
    public BigDecimal getEffectivePrice() {
        BigDecimal factor = BigDecimal.valueOf(100).subtract(discountPercentage).movePointLeft(2);
        return price.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    @JsonIgnore
    public boolean isPurchasable() {
        return active && price.signum() > 0;
    }
}
