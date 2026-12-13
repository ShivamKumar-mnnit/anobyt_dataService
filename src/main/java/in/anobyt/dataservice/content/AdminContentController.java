package in.anobyt.dataservice.content;

import in.anobyt.dataservice.common.AdminCrudController;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@Tag(name = "Admin - Website content")
@RestController
@RequestMapping("/api/v1/admin/content")
public class AdminContentController extends AdminCrudController<WebsiteContent> {

    public AdminContentController(MongoTemplate mongo) {
        super(mongo, WebsiteContent.class);
    }

    @Override
    protected Set<String> filters() {
        return Set.of("section", "status", "slug");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title", "slug");
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("section", "sortOrder");
    }
}
