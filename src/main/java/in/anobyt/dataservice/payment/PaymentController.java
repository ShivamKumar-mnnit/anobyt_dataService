package in.anobyt.dataservice.payment;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.subscription.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Tag(name = "Payments")
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService service;
    private final SubscriptionService subscriptionService;

    public record OrderRequest(@NotBlank String subscriptionId) {
    }

    @Operation(summary = "Payment details of a PENDING or PAYMENT_FAILED subscription, to open or retry the payment")
    @PostMapping("/orders")
    public PaymentCheckout order(AuthUser user, @Valid @RequestBody OrderRequest request) {
        return subscriptionService.resumePayment(user, request.subscriptionId());
    }

    @Operation(summary = "Verify the payment after the provider's checkout returned")
    @PostMapping("/verify")
    public PaymentOrder verify(AuthUser user, @Valid @RequestBody PaymentService.VerifyRequest request) {
        return service.verify(user.id(), request);
    }

    @Operation(summary = "Called by the payment provider. Authenticated by signature")
    @SecurityRequirements
    @PostMapping("/webhooks/{provider}")
    public Map<String, String> webhook(@PathVariable String provider, @RequestBody byte[] body, HttpServletRequest request) {
        Map<String, String> headers = new HashMap<>();
        for (String name : Collections.list(request.getHeaderNames())) {
            headers.put(name.toLowerCase(Locale.ROOT), request.getHeader(name));
        }
        service.handleWebhook(provider, body, headers);
        return Map.of("status", "ok");
    }

    @GetMapping("/history")
    public PageResponse<PaymentOrder> history(AuthUser user, @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return service.history(user.id(), page, size);
    }

    @GetMapping("/orders/{orderId}/receipt")
    public PaymentService.Receipt receipt(AuthUser user, @PathVariable String orderId) {
        return service.receipt(user.id(), orderId);
    }
}
