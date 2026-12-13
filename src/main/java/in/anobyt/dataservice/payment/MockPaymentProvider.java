package in.anobyt.dataservice.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.exception.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/** Simulated gateway for local development and tests. Signatures are checked as with a real one. */
@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "mock")
public class MockPaymentProvider implements PaymentProvider {

    private static final String SECRET = "mock-secret";

    private final ObjectMapper objectMapper;

    public MockPaymentProvider(AppProperties props, ObjectMapper objectMapper) {
        if (props.isProduction()) {
            throw new IllegalStateException("PAYMENT_PROVIDER=mock is not allowed in production");
        }
        this.objectMapper = objectMapper;
    }

    @Override
    public String name() {
        return "mock";
    }

    @Override
    public String publicKey() {
        return "mock_key";
    }

    @Override
    public String createOrder(PaymentOrder order) {
        return "mock_order_" + UUID.randomUUID();
    }

    public static String sign(String providerOrderId, String paymentId) {
        return HmacSignatures.sha256Hex((providerOrderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8), SECRET);
    }

    public static String signWebhook(byte[] body) {
        return HmacSignatures.sha256Hex(body, SECRET);
    }

    @Override
    public ProviderPayment verify(PaymentOrder order, String paymentId, String signature) {
        byte[] signed = (order.getProviderOrderId() + "|" + paymentId).getBytes(StandardCharsets.UTF_8);
        if (!HmacSignatures.matches(signed, SECRET, signature)) {
            throw ApiException.badRequest("INVALID_PAYMENT_SIGNATURE", "The payment could not be verified");
        }
        return new ProviderPayment(paymentId, order.getProviderOrderId(), ProviderPayment.Status.PAID, order.getAmount(),
                order.getCurrency(), "mock", null);
    }

    /** Body: {"id","type":"PAYMENT_PAID","paymentId","providerOrderId","amount","currency"}; header X-Mock-Signature. */
    @Override
    public WebhookEvent parseWebhook(byte[] body, Map<String, String> headers) {
        if (!HmacSignatures.matches(body, SECRET, headers.get("x-mock-signature"))) {
            throw ApiException.badRequest("INVALID_WEBHOOK_SIGNATURE", "Invalid webhook signature");
        }
        try {
            JsonNode e = objectMapper.readTree(body);
            WebhookEvent.Type type = WebhookEvent.Type.valueOf(e.path("type").asText());
            ProviderPayment.Status status = switch (type) {
                case PAYMENT_PAID -> ProviderPayment.Status.PAID;
                case PAYMENT_FAILED -> ProviderPayment.Status.FAILED;
                case REFUNDED -> ProviderPayment.Status.REFUNDED;
                case IGNORED -> ProviderPayment.Status.PENDING;
            };
            return new WebhookEvent(e.path("id").asText(), type, new ProviderPayment(e.path("paymentId").asText(),
                    e.path("providerOrderId").asText(), status, new BigDecimal(e.path("amount").asText("0")),
                    e.path("currency").asText(), "mock", null), "mock_refund_" + e.path("paymentId").asText());
        } catch (IOException | IllegalArgumentException ex) {
            throw ApiException.badRequest("MALFORMED_REQUEST", "Malformed webhook body");
        }
    }

    @Override
    public String refund(PaymentOrder order) {
        return "mock_refund_" + order.getProviderPaymentId();
    }
}
