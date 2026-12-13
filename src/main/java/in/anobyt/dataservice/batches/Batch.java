package in.anobyt.dataservice.batches;

import java.util.Locale;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonProperty;
import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

/** A study group. Created by administrators or by approving a student's BATCH_CREATION request. */
@Getter
@Setter
@Document("batches")
public class Batch extends BaseDocument {

    @NotBlank
    private String name;
    private String description;
    @NotBlank
    private String categoryCode;
    private String trackCode;
    private String mentorId;
    @NotNull
    private LocalDate startDate;
    private LocalDate endDate;
    /** Free text, e.g. "Mon, Wed, Fri 7-8 PM". */
    private String schedule;
    @Min(2)
    @Max(1000)
    private int capacity;
    /** Visible to members only. */
    private String meetingUrl;
    @NotNull
    private Status status = Status.OPEN;

    /** Includes the seats held by invites. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private int memberCount;
    /** The administrator of this batch, by email address. Only a super administrator can change it. Empty: super administrators only. */
    @Email
    @Size(max = 254)
    @Indexed
    private String adminEmail;
    /** Secret part of the join link; everybody who has it can join. Empty: no link. Only administrators see it. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Indexed(unique = true, sparse = true)
    private String joinCode;
    /** The student who asked for this batch. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String requestedBy;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Indexed(unique = true, sparse = true)
    private String requestId;

    public void setAdminEmail(String adminEmail) {
        this.adminEmail = adminEmail == null || adminEmail.isBlank() ? null : adminEmail.strip().toLowerCase(Locale.ROOT);
    }

    public enum Status {
        OPEN, CLOSED, COMPLETED, CANCELLED
    }
}
