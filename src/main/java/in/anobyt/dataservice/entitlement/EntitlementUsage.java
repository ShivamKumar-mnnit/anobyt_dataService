package in.anobyt.dataservice.entitlement;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Usage counter for one entitlement in one period. Changed only with atomic updates. */
@Getter
@Setter
@Document("entitlement_usage")
@CompoundIndex(def = "{'entitlementId': 1, 'periodKey': 1}", unique = true)
public class EntitlementUsage {

    @Id
    private String id;
    private String entitlementId;
    private String periodKey;
    @Indexed
    private String userId;
    private String featureKey;
    private int used;
    private Instant updatedAt;
}
