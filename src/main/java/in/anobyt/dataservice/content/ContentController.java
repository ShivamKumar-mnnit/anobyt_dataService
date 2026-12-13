package in.anobyt.dataservice.content;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.common.PublishStatus;
import in.anobyt.dataservice.exception.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Published website content. Drafts and scheduled items are only visible through the admin endpoints. */
@Tag(name = "Website content")
@SecurityRequirements
@RestController
@RequestMapping("/api/v1/content")
@RequiredArgsConstructor
public class ContentController {

    private final MongoTemplate mongo;

    @GetMapping("/blogs")
    public PageResponse<WebsiteContent> blogs(@RequestParam(required = false) String tag,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        Query query = published().addCriteria(Criteria.where("section").is(WebsiteContent.Section.BLOGS));
        if (tag != null) {
            query.addCriteria(Criteria.where("tags").is(tag));
        }
        query.fields().exclude("body");
        return PageResponse.find(mongo, query, WebsiteContent.class, page, size,
                Sort.by(Sort.Order.desc("publishAt"), Sort.Order.desc("createdAt")));
    }

    @GetMapping("/blogs/{slug}")
    public WebsiteContent blog(@PathVariable String slug) {
        WebsiteContent blog = mongo.findOne(published().addCriteria(Criteria.where("section")
                .is(WebsiteContent.Section.BLOGS).and("slug").is(slug)), WebsiteContent.class);
        if (blog == null) {
            throw ApiException.notFound("CONTENT_NOT_FOUND", "Article not found");
        }
        return blog;
    }

    /** Announcements for everybody. Those for a batch or for chosen students are at /api/v1/announcements. */
    @GetMapping("/announcements")
    public List<Announcement> announcements(@RequestParam(required = false) String category) {
        Query query = published(Criteria.where("batchId").is(null), forAllStudents(), new Criteria().orOperator(Criteria.where("categoryCodes").size(0),
                Criteria.where("categoryCodes").exists(false),
                category == null ? Criteria.where("categoryCodes").exists(true) : Criteria.where("categoryCodes").is(category)));
        return mongo.find(query.with(Sort.by(Sort.Order.desc("pinned"), Sort.Order.desc("createdAt"))).limit(50), Announcement.class);
    }

    @Operation(summary = "Sections: home, about, services, faq, testimonials, contact, footer, navigation, banners")
    @GetMapping("/{section}")
    public List<WebsiteContent> section(@PathVariable String section) {
        WebsiteContent.Section parsed;
        try {
            parsed = WebsiteContent.Section.valueOf(section.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.notFound("CONTENT_NOT_FOUND", "Unknown content section");
        }
        return mongo.find(published().addCriteria(Criteria.where("section").is(parsed)).with(Sort.by("sortOrder")).limit(200),
                WebsiteContent.class);
    }

    /** No single students chosen. */
    static Criteria forAllStudents() {
        return Criteria.where("studentIds.0").exists(false);
    }

    static Query published(Criteria... more) {
        Instant now = Instant.now();
        List<Criteria> all = new ArrayList<>(List.of(
                Criteria.where("status").is(PublishStatus.PUBLISHED),
                new Criteria().orOperator(Criteria.where("publishAt").is(null), Criteria.where("publishAt").lte(now)),
                new Criteria().orOperator(Criteria.where("unpublishAt").is(null), Criteria.where("unpublishAt").gt(now))));
        all.addAll(List.of(more));
        return Query.query(new Criteria().andOperator(all));
    }
}
