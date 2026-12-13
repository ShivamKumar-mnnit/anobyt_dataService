package in.anobyt.dataservice.government;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document("government_results")
@CompoundIndex(name = "source_key", def = "{'sourceId': 1, 'sourceKey': 1}", unique = true)
@CompoundIndex(name = "status_sort", def = "{'status': 1, 'sortDate': -1}")
public class GovernmentResult extends GovernmentRecord {

    private String examinationStage;
    /** Only handed out to signed-in users. */
    private String officialResultUrl;
}
