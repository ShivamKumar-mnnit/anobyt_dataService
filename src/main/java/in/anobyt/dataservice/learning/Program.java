package in.anobyt.dataservice.learning;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.common.PublishStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Getter
@Setter
@Document("programs")
public class Program extends BaseDocument {

    @NotBlank
    private String title;
    private String description;
    private List<String> categoryCodes = List.of();
    private List<String> trackCodes = List.of();
    private String level;
    private Integer durationWeeks;
    private String imageUrl;
    private int sortOrder;
    @NotNull
    private PublishStatus status = PublishStatus.DRAFT;
}
