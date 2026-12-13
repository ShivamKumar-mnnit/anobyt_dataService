package in.anobyt.dataservice.content;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.common.PublishStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
@Document("announcements")
public class Announcement extends BaseDocument {

    @NotBlank
    private String title;
    @NotBlank
    private String message;
    private String linkUrl;
    /** Only members of this batch see it. Empty: everybody; only a super administrator can send those. */
    @Indexed
    private String batchId;
    /** User ids. Only these students see it. Empty = the whole batch, or everybody when there is no batch. */
    @Size(max = 1000)
    private List<String> studentIds = List.of();
    /** Student types, for announcements without a batch. Empty = all types. */
    private List<String> categoryCodes = List.of();
    private boolean pinned;
    @NotNull
    private PublishStatus status = PublishStatus.DRAFT;
    private Instant publishAt;
    private Instant unpublishAt;

    public void setBatchId(String batchId) {
        this.batchId = batchId == null || batchId.isBlank() ? null : batchId;
    }

    public void setStudentIds(List<String> studentIds) {
        this.studentIds = studentIds == null ? List.of() : studentIds.stream().filter(Objects::nonNull).distinct().toList();
    }
}
