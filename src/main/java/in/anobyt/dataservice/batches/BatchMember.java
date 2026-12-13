package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document("batch_members")
@CompoundIndex(def = "{'batchId': 1, 'userId': 1}", unique = true)
public class BatchMember extends BaseDocument {

    private String batchId;
    @Indexed
    private String userId;
    private String name;
    private String email;
}
