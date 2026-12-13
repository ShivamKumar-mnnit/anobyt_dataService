package in.anobyt.dataservice.projects;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.common.AdminCrudController;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mentors.MentorAssignment;
import in.anobyt.dataservice.student.ReferenceDataService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Tag(name = "Admin - Projects")
@RestController
@RequestMapping("/api/v1/admin/projects")
public class AdminProjectController extends AdminCrudController<Project> {

    private final ReferenceDataService referenceData;
    private final ProjectService service;
    private final AdminScope scope;

    public AdminProjectController(MongoTemplate mongo, ReferenceDataService referenceData, ProjectService service, AdminScope scope) {
        super(mongo, Project.class);
        this.referenceData = referenceData;
        this.service = service;
        this.scope = scope;
    }

    @GetMapping("/assignments")
    public PageResponse<ProjectAssignment> assignments(@RequestParam(required = false) ProjectAssignment.Status status,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        Query query = status == null ? new Query() : Query.query(Criteria.where("status").is(status));
        scope.limit(query, "userId", null);
        return PageResponse.find(mongo, query, ProjectAssignment.class, page, size, Sort.by(Sort.Direction.DESC, "updatedAt"));
    }

    @PutMapping("/assignments/{assignmentId}/mentor")
    public ProjectAssignment assignMentor(@PathVariable String assignmentId, @Valid @RequestBody MentorAssignment request) {
        ProjectAssignment assignment = mongo.findById(assignmentId, ProjectAssignment.class);
        if (assignment != null) { // the service answers 404 for unknown ids
            scope.requireStudent(assignment.getUserId());
        }
        return service.assignMentor(assignmentId, request.mentorId());
    }

    @Override
    protected Set<String> filters() {
        return Set.of("status", "difficulty", "categoryCodes");
    }

    @Override
    protected List<String> searchFields() {
        return List.of("title", "techStack");
    }

    @Override
    protected void validate(Project incoming, Project existing) {
        referenceData.requireCategories(incoming.getCategoryCodes());
        Set<String> keys = new HashSet<>();
        incoming.getMilestones().forEach(m -> keys.add(m.key()));
        if (keys.size() != incoming.getMilestones().size()) {
            throw ApiException.badRequest("DUPLICATE_MILESTONE", "Milestone keys must be unique");
        }
    }

    @Override
    protected void checkDelete(Project existing) {
        if (mongo.exists(Query.query(Criteria.where("projectId").is(existing.getId())), ProjectAssignment.class)) {
            throw ApiException.conflict("IN_USE", "Students are enrolled in this project. Set status=ARCHIVED instead");
        }
    }
}
