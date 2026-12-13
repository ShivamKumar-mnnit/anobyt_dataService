package in.anobyt.dataservice.requests;

import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;

/** Something a user asks the super admin for. */
@Getter
@Setter
@Document("user_requests")
@CompoundIndex(def = "{'userId': 1, 'createdAt': -1}")
@CompoundIndex(def = "{'status': 1, 'createdAt': 1}")
public class UserRequest extends BaseDocument {

    private String userId;
    private String userName;
    private String userEmail;
    private Type type;
    private String title;
    private String description;
    private BatchDetails batch;
    /** Plan the user had when asking, so the super admin sees whether it was paid for. */
    private String planCode;
    private Status status;
    private String response;
    private String decidedBy;
    private Instant decidedAt;
    /** Id of what the approval created, e.g. the batch. */
    private String resultId;

    public record BatchDetails(@NotBlank @Size(max = 120) String name, @NotBlank String categoryCode, String trackCode,
                               @NotNull @FutureOrPresent LocalDate startDate, LocalDate endDate,
                               @Size(max = 200) String schedule, @Min(2) @Max(1000) int capacity) {
    }

    public enum Type {
        BATCH_CREATION, ADMIN_ACCESS, MENTOR_CHANGE, REFUND, PROFILE_CHANGE, OTHER
    }

    public enum Status {
        PENDING, APPROVED, REJECTED, WITHDRAWN
    }
}
