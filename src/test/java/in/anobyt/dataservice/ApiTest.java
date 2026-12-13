package in.anobyt.dataservice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.anobyt.dataservice.payment.MockPaymentProvider;
import in.anobyt.dataservice.support.EmbeddedMongo;
import in.anobyt.dataservice.support.FakeServices;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Base of the integration tests: the real application over HTTP with a real MongoDB and signed tokens. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class ApiTest {

    static final FakeServices FAKE = new FakeServices(0);
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @LocalServerPort
    int port;
    @Autowired
    MongoTemplate mongo;
    @Autowired
    ObjectMapper json;

    final User admin = new User("Admin", "ADMIN");
    final User superAdmin = new User("Super Admin", "SUPER_ADMIN");

    record User(String id, String name, String token) {
        User(String name, String role) {
            this(UUID.randomUUID().toString(), name, role);
        }

        User {
            if (!token.contains(".")) {
                token = FAKE.token(id, name, token);
            }
        }

        String email() {
            return name.toLowerCase().replace(' ', '.') + "@example.com";
        }
    }

    record Response(int status, JsonNode body) {
        Response expect(int expected) {
            assertThat(status).as("response: %s", body).isEqualTo(expected);
            return this;
        }

        Response error(int expected, String code) {
            expect(expected);
            assertThat(body.path("error").asText()).isEqualTo(code);
            return this;
        }

        String text(String pointer) {
            return body.at(pointer).asText();
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", EmbeddedMongo::uri);
        registry.add("spring.data.mongodb.database", () -> "data_service_test");
        registry.add("app.auth.issuer", () -> FakeServices.ISSUER);
        registry.add("app.auth.jwk-set-uri", () -> FAKE.url() + "/.well-known/jwks.json");
        registry.add("app.auth.base-url", FAKE::url);
        registry.add("app.compiler.base-url", FAKE::url);
        registry.add("app.compiler.api-key", () -> FakeServices.COMPILER_KEY);
        registry.add("app.payment.provider", () -> "mock");
        registry.add("app.jobs.enabled", () -> "false");
        registry.add("app.mail.enabled", () -> "false");
        registry.add("app.rate-limit.requests-per-minute", () -> "100000");
    }

    static User student() {
        return new User("Student " + UUID.randomUUID().toString().substring(0, 8), "USER");
    }

    /** Map.of for JSON bodies, but accepts null values. */
    static Map<String, Object> body(Object... keysAndValues) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }

    Response get(User user, String path) {
        return call("GET", user, path, null);
    }

    Response post(User user, String path, Object body) {
        return call("POST", user, path, body);
    }

    Response put(User user, String path, Object body) {
        return call("PUT", user, path, body);
    }

    Response delete(User user, String path) {
        return call("DELETE", user, path, null);
    }

    Response call(String method, User user, String path, Object body) {
        try {
            String text = body == null ? "" : json.writeValueAsString(body);
            return raw(method, path, text, user == null ? Map.of() : Map.of("Authorization", "Bearer " + user.token()));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    Response raw(String method, String path, String body, Map<String, String> headers) {
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));
            headers.forEach(request::header);
            HttpResponse<String> response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), parse(response.body()));
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private JsonNode parse(String text) throws IOException {
        return text.startsWith("{") || text.startsWith("[") ? json.readTree(text) : json.getNodeFactory().textNode(text);
    }

    // ---- scenario helpers -----------------------------------------------------------------------------

    void pricePlans() {
        setPrice("STARTER", 500);
        setPrice("GROWTH", 3000);
        setPrice("ELITE", 5000);
    }

    void setPrice(String code, int price) {
        for (JsonNode plan : get(admin, "/api/v1/admin/plans").expect(200).body().path("items")) {
            if (plan.path("code").asText().equals(code)) {
                ((com.fasterxml.jackson.databind.node.ObjectNode) plan).put("price", price).put("discountPercentage", 0);
                put(admin, "/api/v1/admin/plans/" + plan.path("id").asText(), plan).expect(200);
            }
        }
    }

    /** Pays a checkout the way the browser does and returns the verified order. */
    Response pay(User user, Response checkout) {
        String orderId = checkout.text("/payment/orderId");
        Response callback = post(user, "/api/v1/payments/mock/" + orderId + "/pay", null).expect(200);
        return post(user, "/api/v1/payments/verify", callback.body());
    }

    User subscriber(String plan, String category) {
        User user = student();
        pay(user, post(user, "/api/v1/subscriptions", body("plan", plan, "categoryCode", category)).expect(201)).expect(200);
        return user;
    }

    Response webhook(String eventId, String type, String providerOrderId, String paymentId, String amount) {
        try {
            String text = json.writeValueAsString(body("id", eventId, "type", type, "providerOrderId", providerOrderId,
                    "paymentId", paymentId, "amount", amount, "currency", "INR"));
            return raw("POST", "/api/v1/payments/webhooks/mock", text,
                    Map.of("X-Mock-Signature", MockPaymentProvider.signWebhook(text.getBytes())));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    User mentor() {
        User user = new User("Mentor " + UUID.randomUUID().toString().substring(0, 8), "USER");
        post(admin, "/api/v1/admin/mentors", body("name", user.name(), "email", user.email())).expect(201);
        return user;
    }

    String mentorId(User mentor) {
        return get(mentor, "/api/v1/mentor/me").expect(200).text("/id");
    }

    static List<String> texts(JsonNode array, String field) {
        return java.util.stream.StreamSupport.stream(array.spliterator(), false).map(n -> n.path(field).asText()).toList();
    }

    /** Runs the same call in parallel and returns the status codes. */
    static List<Integer> inParallel(int times, java.util.function.Supplier<Response> call) {
        Response[] results = new Response[times];
        Thread[] threads = new Thread[times];
        for (int i = 0; i < times; i++) {
            int index = i;
            threads[i] = new Thread(() -> results[index] = call.get());
            threads[i].start();
        }
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
        return Arrays.stream(results).map(Response::status).sorted().toList();
    }
}
