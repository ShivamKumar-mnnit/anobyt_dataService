package in.anobyt.dataservice.government;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

/** What an import changed in an existing record. */
@Document("government_record_history")
public record GovernmentRecordChange(@Id String id, @Indexed String recordId, String type, Instant changedAt,
                                     Map<String, Change> changes) {

    public record Change(Object from, Object to) {
    }
}
