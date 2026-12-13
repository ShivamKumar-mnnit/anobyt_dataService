package in.anobyt.dataservice.content;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.common.PublishStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Document("announcements")
public class Announcement extends BaseDocument {

    @NotBlank
    private String title;
    @NotBlank
    private String message;
    private String linkUrl;
    /** Empty = everyone. */
    private List<String> categoryCodes = List.of();
    private boolean pinned;
    @NotNull
    private PublishStatus status = PublishStatus.DRAFT;
    private Instant publishAt;
    private Instant unpublishAt;
}
