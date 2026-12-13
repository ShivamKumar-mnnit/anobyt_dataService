package in.anobyt.dataservice.subscription;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.subscription.SubscriptionDtos.CancelRequest;
import in.anobyt.dataservice.subscription.SubscriptionDtos.CheckoutRequest;
import in.anobyt.dataservice.subscription.SubscriptionDtos.CheckoutResponse;
import in.anobyt.dataservice.subscription.SubscriptionDtos.CurrentSubscription;
import in.anobyt.dataservice.subscription.SubscriptionDtos.Quote;
import in.anobyt.dataservice.subscription.SubscriptionDtos.QuoteRequest;
import in.anobyt.dataservice.subscription.SubscriptionDtos.RenewRequest;
import in.anobyt.dataservice.subscription.SubscriptionDtos.SubscriptionView;
import in.anobyt.dataservice.subscription.SubscriptionDtos.UpgradeRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Subscriptions")
@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService service;

    @Operation(summary = "Price preview including discounts, coupon and upgrade credit")
    @PostMapping("/quote")
    public Quote quote(AuthUser user, @Valid @RequestBody QuoteRequest request) {
        return service.quote(user, request.type(), request.plan(), request.couponCode());
    }

    @Operation(summary = "Start a checkout. The subscription stays PENDING until the payment is verified")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutResponse create(AuthUser user, @Valid @RequestBody CheckoutRequest request) {
        return service.checkout(user, Subscription.Type.NEW, request.plan(), request.categoryCode(), request.couponCode());
    }

    @PostMapping("/renew")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutResponse renew(AuthUser user, @Valid @RequestBody RenewRequest request) {
        return service.checkout(user, Subscription.Type.RENEWAL, request.plan(), null, request.couponCode());
    }

    @PostMapping("/upgrade")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutResponse upgrade(AuthUser user, @Valid @RequestBody UpgradeRequest request) {
        return service.checkout(user, Subscription.Type.UPGRADE, request.plan(), null, request.couponCode());
    }

    @Operation(summary = "Cancel at the end of the paid period")
    @PostMapping("/cancel")
    public SubscriptionView cancel(AuthUser user, @Valid @RequestBody(required = false) CancelRequest request) {
        return service.cancel(user, request == null ? null : request.reason());
    }

    @GetMapping("/me")
    public CurrentSubscription me(AuthUser user) {
        return service.current(user.id());
    }

    @GetMapping("/history")
    public PageResponse<SubscriptionView> history(AuthUser user, @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return service.history(user.id(), page, size);
    }

    @GetMapping("/{id}")
    public SubscriptionView get(AuthUser user, @PathVariable String id) {
        return service.get(user, id);
    }
}
