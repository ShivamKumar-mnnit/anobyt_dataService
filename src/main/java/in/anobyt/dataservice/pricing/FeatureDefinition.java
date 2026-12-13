package in.anobyt.dataservice.pricing;

import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.Map;

/** One row of the plan comparison: a feature, whom it applies to and how it is called for each category. */
@Getter
@Setter
@Document("features")
public class FeatureDefinition extends BaseDocument {

    @NotBlank
    @Pattern(regexp = "[A-Z0-9_]{2,60}", message = "must be upper-case letters, digits and underscores")
    @Indexed(unique = true)
    private String key;
    @NotBlank
    private String name;
    private String description;
    private String group;
    private int sortOrder;
    /** Empty = all categories. */
    private List<String> categoryCodes = List.of();
    /** Optional track-specific name per category code, e.g. CLASS_11_12 -> "STEM activities". */
    private Map<String, String> categoryNames = Map.of();

    public boolean appliesTo(String categoryCode) {
        return categoryCode == null || categoryCodes == null || categoryCodes.isEmpty()
                || categoryCodes.contains(categoryCode);
    }

    public String nameFor(String categoryCode) {
        return categoryCode == null || categoryNames == null ? name : categoryNames.getOrDefault(categoryCode, name);
    }
}
