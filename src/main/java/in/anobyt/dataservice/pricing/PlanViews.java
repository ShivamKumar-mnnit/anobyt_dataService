package in.anobyt.dataservice.pricing;

import in.anobyt.dataservice.entitlement.UsagePeriod;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Public representations of plans. */
public final class PlanViews {

    private PlanViews() {
    }

    public record PlanView(String id, String code, String name, String tagline, String description, int durationMonths,
                           BigDecimal price, BigDecimal discountPercentage, BigDecimal effectivePrice, String currency,
                           int tier, boolean highlighted, boolean purchasable, List<String> benefits) {

        public static PlanView of(Plan p) {
            return new PlanView(p.getId(), p.getCode(), p.getName(), p.getTagline(), p.getDescription(),
                    p.getDurationMonths(), p.getPrice(), p.getDiscountPercentage(), p.getEffectivePrice(),
                    p.getCurrency(), p.getTier(), p.isHighlighted(), p.isPurchasable(), p.getBenefits());
        }
    }

    public record FeatureView(String featureKey, String name, String description, String group, FeatureValue value) {
    }

    public record FeatureValue(boolean included, Integer limit, UsagePeriod period, String level, String display) {

        static FeatureValue of(PlanFeature f) {
            return f == null
                    ? new FeatureValue(false, null, null, null, "Not included")
                    : new FeatureValue(f.isEnabled(), f.getLimit(), f.getPeriod(), f.getLevel(), f.display());
        }
    }

    public record ComparisonRow(String featureKey, String name, String description, String group,
                                Map<String, FeatureValue> values) {
    }

    /** {@code rows[].values} is keyed by plan code. */
    public record Comparison(String categoryCode, List<PlanView> plans, List<ComparisonRow> rows) {
    }
}
