package in.anobyt.dataservice.government;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Fields that jobs and results share. A record is identified by its source and the key it has there. */
@Getter
@Setter
public abstract class GovernmentRecord extends BaseDocument {

    public enum Status { ACTIVE, ARCHIVED }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String sourceId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String sourceKey;
    private String sourceName;
    /** Page of the source that lists the record. */
    private String sourceUrl;

    @NotBlank
    @Size(max = 500)
    private String title;
    private String organization;
    private String examinationName;
    private String examCategory;
    private String state;
    private String officialNotificationUrl;

    /** Publication date given by the source. Null when the source gives none: never the time of the import. */
    private Instant publishedAt;
    /** Order of the lists: the publication date, or the best date known. Records without any date (null) come last. */
    @JsonIgnore
    private Instant sortDate;

    private Status status = Status.ACTIVE;
    /** Last import that still found the record at its source. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant lastSeenAt;
    /** Created or changed by an administrator: imports leave the record alone. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private boolean managedByAdmin;
}
