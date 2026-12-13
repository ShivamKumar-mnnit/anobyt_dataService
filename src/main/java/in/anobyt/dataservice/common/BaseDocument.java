package in.anobyt.dataservice.common;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;

import java.time.Instant;

/** Common fields. They are READ_ONLY in JSON, so a request body can never set them. */
@Getter
@Setter
public abstract class BaseDocument {

    @Id
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String id;

    /** Optimistic lock: a concurrent change makes the second save fail with 409 instead of losing data. */
    @Version
    @JsonIgnore
    private Long version;

    @CreatedDate
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant createdAt;

    @LastModifiedDate
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant updatedAt;
}
