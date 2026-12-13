package in.anobyt.dataservice.entitlement;

import java.time.Instant;

/** limit/remaining are absent for unlimited features. reason is present only when allowed is false. */
public record EntitlementView(String featureKey, boolean allowed, String reason, String level, Integer limit,
                              Integer used, Integer remaining, UsagePeriod period, Instant resetsAt, Instant validUntil) {

    static EntitlementView denied(String featureKey, String reason) {
        return new EntitlementView(featureKey, false, reason, null, null, null, null, null, null, null);
    }
}
