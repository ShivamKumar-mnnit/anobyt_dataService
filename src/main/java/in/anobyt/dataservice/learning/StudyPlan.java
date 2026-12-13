package in.anobyt.dataservice.learning;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Roadmap, revision schedule or weekly goals: written by the student or assigned by a mentor / administrator. */
@Getter
@Setter
@Document("study_plans")
public class StudyPlan extends BaseDocument {

    @Indexed
    private String userId;
    private String title;
    private String description;
    private List<Task> tasks;
    private String createdBy;
    /** True if it was assigned by staff; the student can then complete tasks but not delete the plan. */
    private boolean assigned;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Task {
        private String id;
        private String title;
        private LocalDate dueDate;
        private boolean completed;
        private Instant completedAt;
    }
}
