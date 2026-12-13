package in.anobyt.dataservice.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.function.Supplier;

/** Razorpay Orders API. Docs: https://razorpay.com/docs/api/ */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "razorpay")
public class RazorpayPaymentProvider implements PaymentProvider {

    private final AppProperties.Razorpay config;
    private final RestClient client;
    private final ObjectMapper objectMapper;

    public RazorpayPaymentProvider(AppProperties props, RestClient.Builder builder, ObjectMapper objectMapper) {
        this.config = props.payment().razorpay();
        this.objectMapper = objectMapper;
        if (!StringUtils.hasText(config.keyId()) || !StringUtils.hasText(config.keySecret())
                || !StringUtils.hasText(config.webhookSecret())) {
            throw new IllegalStateException("PAYMENT_PROVIDER=razorpay needs RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET "
                    + "and RAZORPAY_WEBHOOK_SECRET");
        }
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.client = builder.baseUrl(config.baseUrl()).requestFactory(factory)
                .defaultHeaders(h -> h.setBasicAuth(config.keyId(), config.keySecret())).build();
    }

    @Override
    public String name() {
        return "razorpay";
    }

    @Override
    public String publicKey() {
        return config.keyId();
    }

    @Override
    public String createOrder(PaymentOrder order) {
        JsonNode response = call(() -> client.post().uri("/orders")
                .body(Map.of("amount", Money.toMinorUnits(order.getAmount()), "currency", order.getCurrency(),
                        "receipt", order.getId(), "notes", Map.of("orderId", order.getId())))
                .retrieve().body(JsonNode.class));
        return response.path("id").asText();
    }

    @Override
    public ProviderPayment verify(PaymentOrder order, String paymentId, String signature) {
        byte[] signed = (order.getProviderOrderId() + "|" + paymentId).getBytes(StandardCharsets.UTF_8);
        if (!HmacSignatures.matches(signed, config.keySecret(), signature)) {
            throw ApiException.badRequest("INVALID_PAYMENT_SIGNATURE", "The payment could not be verified");
        }
        JsonNode payment = call(() -> client.get().uri("/payments/{id}", paymentId).retrieve().body(JsonNode.class));
        if ("authorized".equals(payment.path("status").asText())) {
            // Only reached when automatic capture is off in the Razorpay dashboard.
            payment = call(() -> client.post().uri("/payments/{id}/capture", paymentId)
                    .body(Map.of("amount", Money.toMinorUnits(order.getAmount()), "currency", order.getCurrency()))
                    .retrieve().body(JsonNode.class));
        }
        return toPayment(payment);
    }

    @Override
    public WebhookEvent parseWebhook(byte[] body, Map<String, String> headers) {
        if (!HmacSignatures.matches(body, config.webhookSecret(), headers.get("x-razorpay-signature"))) {
            throw ApiException.badRequest("INVALID_WEBHOOK_SIGNATURE", "Invalid webhook signature");
        }
        JsonNode event;
        try {
            event = objectMapper.readTree(body);
        } catch (IOException e) {
            throw ApiException.badRequest("MALFORMED_REQUEST", "Malformed webhook body");
        }
        // Without the id header, the body hash still identifies a repeated delivery.
        String id = headers.getOrDefault("x-razorpay-event-id", HmacSignatures.sha256Hex(body, config.webhookSecret()));
        JsonNode payment = event.path("payload").path("payment").path("entity");
        JsonNode refund = event.path("payload").path("refund").path("entity");
        WebhookEvent.Type type = switch (event.path("event").asText()) {
            case "payment.captured", "order.paid" -> WebhookEvent.Type.PAYMENT_PAID;
            case "payment.failed" -> WebhookEvent.Type.PAYMENT_FAILED;
            // Partial refunds made in the Razorpay dashboard do not end the subscription.
            case "refund.processed" -> "full".equals(payment.path("refund_status").asText())
                    ? WebhookEvent.Type.REFUNDED : WebhookEvent.Type.IGNORED;
            default -> WebhookEvent.Type.IGNORED;
        };
        return new WebhookEvent(id, type, type == WebhookEvent.Type.IGNORED ? null : toPayment(payment),
                refund.path("id").asText(null));
    }

    @Override
    public String refund(PaymentOrder order) {
        return call(() -> client.post().uri("/payments/{id}/refund", order.getProviderPaymentId())
                .body(Map.of("amount", Money.toMinorUnits(order.getAmount()), "notes", Map.of("orderId", order.getId())))
                .retrieve().body(JsonNode.class)).path("id").asText();
    }

    private static ProviderPayment toPayment(JsonNode p) {
        ProviderPayment.Status status = switch (p.path("status").asText()) {
            case "captured" -> ProviderPayment.Status.PAID;
            case "failed" -> ProviderPayment.Status.FAILED;
            case "refunded" -> ProviderPayment.Status.REFUNDED;
            default -> ProviderPayment.Status.PENDING;
        };
        return new ProviderPayment(p.path("id").asText(), p.path("order_id").asText(), status,
                BigDecimal.valueOf(p.path("amount").asLong(), 2), p.path("currency").asText(),
                p.path("method").asText(null), p.path("error_description").asText(null));
    }

    private static JsonNode call(Supplier<JsonNode> request) {
        try {
            JsonNode response = request.get();
            if (response == null) {
                throw new RestClientException("Empty response");
            }
            return response;
        } catch (RestClientException e) {
            log.error("Razorpay request failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
                    "The payment provider did not respond correctly. Please try again");
        }
    }
}
