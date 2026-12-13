package in.anobyt.dataservice.content;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.common.PublishStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** One block of website content. {@code data} holds section-specific extras such as button labels or menu links. */
@Getter
@Setter
@Document("website_contents")
@CompoundIndex(def = "{'section': 1, 'slug': 1}", unique = true)
public class WebsiteContent extends BaseDocument {

    @NotNull
    private Section section;
    @NotBlank
    @Pattern(regexp = "[a-z0-9-]{1,120}", message = "must be lower-case letters, digits and hyphens")
    private String slug;
    @NotBlank
    private String title;
    private String subtitle;
    private String body;
    private String imageUrl;
    private Map<String, Object> data;
    private List<String> tags = List.of();
    private String author;
    private int sortOrder;
    @NotNull
    private PublishStatus status = PublishStatus.DRAFT;
    /** Optional scheduled publication window. */
    private Instant publishAt;
    private Instant unpublishAt;

    public enum Section {
        HOME, ABOUT, SERVICES, FAQ, TESTIMONIALS, BLOGS, CONTACT, FOOTER, NAVIGATION, BANNERS
    }
}
