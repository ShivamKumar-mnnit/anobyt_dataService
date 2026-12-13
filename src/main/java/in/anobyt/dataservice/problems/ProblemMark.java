package in.anobyt.dataservice.problems;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** What one user keeps about a problem: bookmark, private note and the "done" tick. */
@Getter
@Setter
@Document("problem_marks")
@CompoundIndex(def = "{'userId': 1, 'problemId': 1}", unique = true)
public class ProblemMark extends BaseDocument {

    private String userId;
    private String problemId;
    private boolean bookmarked;
    private boolean done;
    private String note;
}
