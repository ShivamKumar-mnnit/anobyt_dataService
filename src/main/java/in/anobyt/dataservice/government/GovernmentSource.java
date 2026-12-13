package in.anobyt.dataservice.government;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Switch and last outcome of one source. */
@Getter
@Setter
@Document("government_sources")
public class GovernmentSource {

    @Id
    private String id;
    private String name;
    private String homepage;
    private boolean enabled;
    private Instant lastRunAt;
    private Instant lastSuccessAt;
    /** Null after a successful run. */
    private String lastError;
}
