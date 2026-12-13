package in.anobyt.dataservice.learning;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** Its existence means the student completed the resource. */
@Getter
@Setter
@Document("learning_progress")
@CompoundIndex(def = "{'userId': 1, 'resourceId': 1}", unique = true)
public class ResourceProgress extends BaseDocument {

    private String userId;
    private String resourceId;
}
