package in.anobyt.dataservice.subscription;

import in.anobyt.dataservice.batches.AdminScope;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.subscription.SubscriptionDtos.GrantRequest;
import in.anobyt.dataservice.subscription.SubscriptionDtos.ReasonRequest;
import in.anobyt.dataservice.subscription.SubscriptionDtos.SubscriptionView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin - Subscriptions and payments")
@RestController
@RequestMapping("/api/v1/admin/subscriptions")
@RequiredArgsConstructor
public class AdminSubscriptionController {

    private final SubscriptionService service;
    private final MongoTemplate mongo;
    private final AdminScope scope;

    @GetMapping
    public PageResponse<Subscription> list(@RequestParam(required = false) Subscription.Status status,
                                           @RequestParam(required = false) String planCode,
                                           @RequestParam(required = false) String userId,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        Query query = new Query();
        if (status != null) {
            query.addCriteria(Criteria.where("status").is(status));
        }
        if (planCode != null) {
            query.addCriteria(Criteria.where("planCode").is(planCode));
        }
        scope.limit(query, "userId", userId);
        return PageResponse.find(mongo, query, Subscription.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Operation(summary = "Give a student a subscription without payment")
    @PostMapping("/grant")
    @ResponseStatus(HttpStatus.CREATED)
    public SubscriptionView grant(@Valid @RequestBody GrantRequest request) {
        scope.requireStudent(request.userId());
        return service.grant(request);
    }

    @PostMapping("/{id}/suspend")
    public SubscriptionView suspend(@PathVariable String id, @Valid @RequestBody ReasonRequest request) {
        requireVisible(id);
        return service.suspend(id, request.reason());
    }

    @PostMapping("/{id}/resume")
    public SubscriptionView resume(@PathVariable String id, @Valid @RequestBody ReasonRequest request) {
        requireVisible(id);
        return service.resume(id, request.reason());
    }

    @Operation(summary = "End a subscription immediately, without refund")
    @PostMapping("/{id}/cancel")
    public SubscriptionView cancel(@PathVariable String id, @Valid @RequestBody ReasonRequest request) {
        requireVisible(id);
        return service.terminate(id, request.reason());
    }

    private void requireVisible(String id) {
        Subscription subscription = mongo.findById(id, Subscription.class);
        if (subscription != null) { // the service answers 404 for unknown ids
            scope.requireStudent(subscription.getUserId());
        }
    }
}
