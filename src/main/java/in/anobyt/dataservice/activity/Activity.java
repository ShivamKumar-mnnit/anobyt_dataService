package in.anobyt.dataservice.activity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Setter
@Document("activities")
@CompoundIndex(def = "{'userId': 1, 'at': -1}")
@CompoundIndex(def = "{'userId': 1, 'day': 1}")
public class Activity {

    @Id
    private String id;
    private String userId;
    private ActivityType type;
    private String title;
    /** Id of the problem, test, subscription ... so the frontend can link to it. */
    private String referenceId;
    @Indexed
    private Instant at;
    /** Local calendar day (yyyy-MM-dd) for the activity calendar and streaks. */
    @JsonIgnore
    private String day;
    @JsonIgnore
    private boolean learning;
    @JsonIgnore
    @Indexed(unique = true, sparse = true)
    private String dedupeKey;
}
