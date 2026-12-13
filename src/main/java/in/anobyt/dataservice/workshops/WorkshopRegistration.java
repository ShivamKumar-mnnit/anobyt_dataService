package in.anobyt.dataservice.workshops;

import com.fasterxml.jackson.annotation.JsonIgnore;
import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** Deleted when the student cancels, so registering again is possible. */
@Getter
@Setter
@Document("workshop_registrations")
@CompoundIndex(def = "{'workshopId': 1, 'userId': 1}", unique = true)
@CompoundIndex(def = "{'userId': 1, 'createdAt': -1}")
public class WorkshopRegistration extends BaseDocument {

    private String workshopId;
    private String userId;
    private String studentName;
    private String studentEmail;
    private boolean attended;
    @JsonIgnore
    private String usageId;
}
