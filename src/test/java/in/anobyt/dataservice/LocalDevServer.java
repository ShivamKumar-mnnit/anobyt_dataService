package in.anobyt.dataservice;

import in.anobyt.dataservice.support.EmbeddedMongo;
import in.anobyt.dataservice.support.FakeServices;
import org.springframework.boot.SpringApplication;

import java.util.Map;

/**
 * The complete service without any setup: temporary MongoDB, mock payments, fake auth and compiler services.
 * Start with {@code ./mvnw spring-boot:test-run}. Get a token from http://localhost:9099/token?role=USER
 * (or ADMIN, SUPER_ADMIN). All data is lost on exit.
 */
public final class LocalDevServer {

    public static void main(String[] args) {
        FakeServices fake = new FakeServices(9099);
        SpringApplication app = new SpringApplication(DataServiceApplication.class);
        app.setDefaultProperties(Map.of());
        app.addInitializers(context -> context.getEnvironment().getPropertySources().addFirst(
                new org.springframework.core.env.MapPropertySource("local-dev", Map.of(
                        "spring.data.mongodb.uri", EmbeddedMongo.uri(),
                        "spring.data.mongodb.database", "local_dev",
                        "app.environment", "development",
                        "app.auth.issuer", FakeServices.ISSUER,
                        "app.auth.jwk-set-uri", fake.url() + "/.well-known/jwks.json",
                        "app.auth.base-url", fake.url(),
                        "app.compiler.base-url", fake.url(),
                        "app.compiler.api-key", FakeServices.COMPILER_KEY,
                        "app.payment.provider", "mock",
                        "app.mail.enabled", "false"))));
        app.run(args);
    }
}
