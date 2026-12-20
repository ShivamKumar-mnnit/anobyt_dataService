package in.anobyt.dataservice.mcqs;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

/** What one user answered when practising a question. Answers given in tests are stored with the test attempt. */
@Getter
@Setter
@Document("mcq_answers")
@CompoundIndex(def = "{'userId': 1, 'mcqId': 1}", unique = true)
public class McqAnswer extends BaseDocument {

    private String userId;
    private String mcqId;
    /** The last answer. */
    private List<String> options = List.of();
    private int attempts;
    /** Stays true once the question was answered correctly. */
    private boolean solved;
}
