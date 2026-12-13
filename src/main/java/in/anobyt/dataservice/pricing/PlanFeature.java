package in.anobyt.dataservice.pricing;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.entitlement.UsagePeriod;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * What a plan allows for one feature. A row with a categoryCode overrides the plan's general row for
 * students of that category.
 */
@Getter
@Setter
@Document("plan_features")
public class PlanFeature extends BaseDocument {

    @NotBlank
    private String planCode;
    @NotBlank
    private String featureKey;
    private String categoryCode;
    private boolean enabled = true;
    /** Null = unlimited. */
    @Min(1)
    private Integer limit;
    /** Required when a limit is set. */
    private UsagePeriod period;
    /** Free text such as BASIC, STANDARD, ADVANCED, PRIORITY. */
    private String level;
    /** Text for the comparison table, e.g. "4/month". Derived from the limit when empty. */
    private String displayValue;

    public String display() {
        if (displayValue != null && !displayValue.isBlank()) {
            return displayValue;
        }
        if (!enabled) {
            return "Not included";
        }
        if (limit == null) {
            return "Included";
        }
        return switch (period) {
            case WEEKLY -> limit + "/week";
            case MONTHLY -> limit + "/month";
            case SUBSCRIPTION -> limit + " total";
        };
    }
}
