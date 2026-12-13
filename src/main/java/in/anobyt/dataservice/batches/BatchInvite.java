package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** An email address from an imported list whose owner has not used the platform yet. It holds a seat in the batch. */
@Getter
@Setter
@Document("batch_invites")
@CompoundIndex(def = "{'batchId': 1, 'email': 1}", unique = true)
public class BatchInvite extends BaseDocument {

    private String batchId;
    /** Lower case. */
    @Indexed
    private String email;
}
