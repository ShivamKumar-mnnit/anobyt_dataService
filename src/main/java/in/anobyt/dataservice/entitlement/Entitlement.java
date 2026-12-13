package in.anobyt.dataservice.entitlement;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** A feature granted to one user by one subscription: a snapshot, so later plan changes do not alter it. */
@Getter
@Setter
@Document("entitlements")
@CompoundIndex(def = "{'subscriptionId': 1, 'featureKey': 1}", unique = true)
@CompoundIndex(def = "{'userId': 1, 'featureKey': 1, 'active': 1, 'endsAt': 1}")
public class Entitlement extends BaseDocument {

    private String userId;
    private String subscriptionId;
    private String featureKey;
    private Integer limit;
    private UsagePeriod period;
    private String level;
    private Instant startsAt;
    private Instant endsAt;
    /** False once the subscription is suspended, cancelled, refunded or expired. */
    private boolean active;
}
