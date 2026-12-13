package in.anobyt.dataservice.payment;

import in.anobyt.dataservice.common.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Payment records are read-only, also for administrators. The only action is a refund through the provider. */
@Tag(name = "Admin - Subscriptions and payments")
@RestController
@RequestMapping("/api/v1/admin/payments/orders")
@RequiredArgsConstructor
public class AdminPaymentController {

    private final PaymentService service;
    private final MongoTemplate mongo;

    public record RefundRequest(@NotBlank @Size(max = 500) String reason) {
    }

    @GetMapping
    public PageResponse<PaymentOrder> list(@RequestParam(required = false) PaymentOrder.Status status,
                                           @RequestParam(required = false) String userId,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        Query query = new Query();
        if (status != null) {
            query.addCriteria(Criteria.where("status").is(status));
        }
        if (userId != null) {
            query.addCriteria(Criteria.where("userId").is(userId));
        }
        return PageResponse.find(mongo, query, PaymentOrder.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @GetMapping("/{orderId}/transactions")
    public List<PaymentTransaction> transactions(@PathVariable String orderId) {
        return mongo.find(Query.query(Criteria.where("orderId").is(orderId)).with(Sort.by("createdAt")), PaymentTransaction.class);
    }

    @PostMapping("/{orderId}/refund")
    public PaymentOrder refund(@PathVariable String orderId, @Valid @RequestBody RefundRequest request) {
        return service.refund(orderId, request.reason());
    }
}
