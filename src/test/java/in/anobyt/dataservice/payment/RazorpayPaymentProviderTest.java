package in.anobyt.dataservice.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.exception.ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Checks requests, signatures and event mapping against a local server that answers like Razorpay. */
class RazorpayPaymentProviderTest {

    private final Map<String, String> answers = new ConcurrentHashMap<>();
    private final Map<String, String> received = new ConcurrentHashMap<>();
    private HttpServer server;
    private RazorpayPaymentProvider provider;
    private PaymentOrder order;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", ex -> {
            String call = ex.getRequestMethod() + " " + ex.getRequestURI().getPath();
            received.put(call, new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = answers.getOrDefault(call, "").getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "application/json");
            ex.sendResponseHeaders(body.length == 0 ? 500 : 200, body.length == 0 ? -1 : body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.start();
        AppProperties props = new AppProperties("test", null, null, null, null, null, null,
                new AppProperties.Payment("razorpay", null, new AppProperties.Razorpay(
                        "http://localhost:" + server.getAddress().getPort(), "key", "secret", "hook")), null, null, null, null, null);
        provider = new RazorpayPaymentProvider(props, RestClient.builder(), new ObjectMapper());
        order = new PaymentOrder();
        order.setId("o1");
        order.setProviderOrderId("order_1");
        order.setAmount(new BigDecimal("499.50"));
        order.setCurrency("INR");
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private static String payment(String status) {
        return "{\"id\":\"pay_1\",\"order_id\":\"order_1\",\"status\":\"" + status + "\",\"amount\":49950,\"currency\":\"INR\",\"method\":\"upi\"}";
    }

    @Test
    void createsOrderInPaise() {
        answers.put("POST /orders", "{\"id\":\"order_1\"}");
        assertThat(provider.createOrder(order)).isEqualTo("order_1");
        assertThat(received.get("POST /orders")).contains("\"amount\":49950", "\"currency\":\"INR\"");
    }

    @Test
    void verifiesSignatureAndCapturesAuthorizedPayments() {
        String signature = HmacSignatures.sha256Hex("order_1|pay_1".getBytes(), "secret");
        answers.put("GET /payments/pay_1", payment("authorized"));
        answers.put("POST /payments/pay_1/capture", payment("captured"));
        ProviderPayment result = provider.verify(order, "pay_1", signature);
        assertThat(result.status()).isEqualTo(ProviderPayment.Status.PAID);
        assertThat(result.amount()).isEqualByComparingTo("499.50");
        assertThatThrownBy(() -> provider.verify(order, "pay_2", signature)).isInstanceOf(ApiException.class);
    }

    @Test
    void providerFailureIsReportedAsBadGateway() {
        assertThatThrownBy(() -> provider.createOrder(order)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getCode()).isEqualTo("PAYMENT_PROVIDER_ERROR"));
    }

    @Test
    void mapsWebhookEvents() {
        assertThat(event("payment.captured", payment("captured")).type()).isEqualTo(WebhookEvent.Type.PAYMENT_PAID);
        assertThat(event("payment.failed", payment("failed")).type()).isEqualTo(WebhookEvent.Type.PAYMENT_FAILED);
        assertThat(event("invoice.paid", payment("captured")).type()).isEqualTo(WebhookEvent.Type.IGNORED);
        assertThat(event("refund.processed", "{\"id\":\"pay_1\",\"status\":\"captured\",\"refund_status\":\"partial\"}").type()).isEqualTo(WebhookEvent.Type.IGNORED);
        assertThat(event("refund.processed", "{\"id\":\"pay_1\",\"status\":\"refunded\",\"refund_status\":\"full\"}").type()).isEqualTo(WebhookEvent.Type.REFUNDED);
        assertThatThrownBy(() -> provider.parseWebhook("{}".getBytes(), Map.of("x-razorpay-signature", "bad"))).isInstanceOf(ApiException.class);
    }

    private WebhookEvent event(String name, String payment) {
        byte[] body = ("{\"event\":\"" + name + "\",\"payload\":{\"payment\":{\"entity\":" + payment + "}}}").getBytes();
        return provider.parseWebhook(body, Map.of("x-razorpay-signature", HmacSignatures.sha256Hex(body, "hook"), "x-razorpay-event-id", "evt_1"));
    }
}
