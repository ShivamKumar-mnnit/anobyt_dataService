package in.anobyt.dataservice.content;

import in.anobyt.dataservice.batches.BatchService;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.StudentProfile;
import in.anobyt.dataservice.student.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "Batches")
@RestController
@RequestMapping("/api/v1/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private final MongoTemplate mongo;
    private final BatchService batches;
    private final StudentService students;

    /** {@code personal}: sent to chosen students, the caller is one of them. */
    public record AnnouncementView(String id, String title, String message, String linkUrl, boolean pinned, String batchId,
                                   String batchName, boolean personal, Instant createdAt) {
    }

    @Operation(summary = "Announcements for the caller: of their batches, sent to them personally, and for everybody. Pinned and newest first")
    @GetMapping
    public List<AnnouncementView> mine(AuthUser user) {
        Map<String, String> names = batches.mine(user.id()).stream()
                .collect(Collectors.toMap(BatchService.BatchView::id, BatchService.BatchView::name));
        String category = students.find(user.id()).map(StudentProfile::getCategoryCode).orElse(null);
        Criteria forAllTypes = new Criteria().orOperator(Criteria.where("categoryCodes").size(0), Criteria.where("categoryCodes").exists(false),
                Criteria.where("categoryCodes").is(category));
        Criteria audience = new Criteria().orOperator(Criteria.where("batchId").in(names.keySet()),
                new Criteria().andOperator(Criteria.where("batchId").is(null), forAllTypes));
        Criteria chosen = new Criteria().orOperator(ContentController.forAllStudents(), Criteria.where("studentIds").is(user.id()));
        return mongo.find(ContentController.published(audience, chosen)
                        .with(Sort.by(Sort.Order.desc("pinned"), Sort.Order.desc("createdAt"))).limit(50), Announcement.class).stream()
                .map(a -> new AnnouncementView(a.getId(), a.getTitle(), a.getMessage(), a.getLinkUrl(), a.isPinned(), a.getBatchId(),
                        a.getBatchId() == null ? null : names.get(a.getBatchId()),
                        !a.getStudentIds().isEmpty(), a.getCreatedAt())).toList();
    }
}
