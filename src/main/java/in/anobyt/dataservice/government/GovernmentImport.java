package in.anobyt.dataservice.government;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

/** One run of the importer. */
@Document("government_sync_logs")
public record GovernmentImport(@Id String id, Trigger trigger, @Indexed Instant startedAt, Instant finishedAt,
                               Outcome status, int added, int updated, int unchanged, List<SourceRun> sources) {

    public enum Trigger { SCHEDULE, ADMIN, IMPORT_KEY }

    /** PARTIAL: at least one source failed. Records of a failed source stay as they were. */
    public enum Outcome { SUCCESS, PARTIAL, FAILED }

    public record SourceRun(String source, Outcome status, int jobsFound, int resultsFound,
                            int added, int updated, int unchanged, String error) {
    }
}
