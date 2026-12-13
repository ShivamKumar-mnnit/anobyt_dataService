package in.anobyt.dataservice.content;

import in.anobyt.dataservice.common.AdminCrudController;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@Tag(name = "Admin - Website content")
@RestController
@RequestMapping("/api/v1/admin/announcements")
public class AdminAnnouncementController extends AdminCrudController<Announcement> {

    public AdminAnnouncementController(MongoTemplate mongo) {
        super(mongo, Announcement.class);
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status");
    }
}
