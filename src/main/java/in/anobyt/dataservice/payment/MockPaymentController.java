package in.anobyt.dataservice.payment;

import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Stands in for the gateway's checkout window. Exists only with PAYMENT_PROVIDER=mock. */
@Tag(name = "Payments")
@RestController
@RequestMapping("/api/v1/payments/mock")
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "mock")
@RequiredArgsConstructor
public class MockPaymentController {

    private final PaymentService paymentService;

    /** "Pays" the order and returns the body to send to POST /api/v1/payments/verify. */
    @PostMapping("/{orderId}/pay")
    public PaymentService.VerifyRequest pay(AuthUser user, @PathVariable String orderId) {
        PaymentOrder order = paymentService.requireOwnOrder(user.id(), orderId);
        String paymentId = "mock_pay_" + UUID.randomUUID();
        return new PaymentService.VerifyRequest(orderId, paymentId, MockPaymentProvider.sign(order.getProviderOrderId(), paymentId));
    }
}
