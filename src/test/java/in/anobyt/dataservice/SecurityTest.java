package in.anobyt.dataservice;

import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import in.anobyt.dataservice.support.FakeServices;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityTest extends ApiTest {

    @Test
    void publicEndpointsNeedNoTokenAndIgnoreStaleOnes() {
        get(null, "/api/v1/plans").expect(200);
        get(null, "/api/v1/content/home").expect(200);
        get(null, "/actuator/health").expect(200);
        raw("GET", "/api/v1/plans", "", Map.of("Authorization", "Bearer expired")).expect(200);
    }

    @Test
    void protectedEndpointsRejectMissingAndInvalidTokens() throws Exception {
        String path = "/api/v1/students/me";
        get(null, path).error(401, "UNAUTHORIZED");
        Instant later = Instant.now().plusSeconds(600);
        var key = FAKE.key();
        String id = "user";
        assertRejected(path, FakeServices.token(new RSAKeyGenerator(2048).keyID("test-key").generate(), id, "A", "USER", FakeServices.ISSUER, FakeServices.AUDIENCE, "access", later));
        assertRejected(path, FakeServices.token(key, id, "A", "USER", "https://evil.test", FakeServices.AUDIENCE, "access", later));
        assertRejected(path, FakeServices.token(key, id, "A", "USER", FakeServices.ISSUER, "other-service", "access", later));
        assertRejected(path, FakeServices.token(key, id, "A", "USER", FakeServices.ISSUER, FakeServices.AUDIENCE, "refresh", later));
        assertRejected(path, FakeServices.token(key, id, "A", "USER", FakeServices.ISSUER, FakeServices.AUDIENCE, "access", Instant.now().minusSeconds(120)));
    }

    private void assertRejected(String path, String token) {
        raw("GET", path, "", Map.of("Authorization", "Bearer " + token)).error(401, "UNAUTHORIZED");
    }

    @Test
    void acceptsTokenWithoutBearerPrefix() {
        raw("GET", "/api/v1/students/me", "", Map.of("Authorization", student().token())).expect(200);
    }

    @Test
    void adminAndMentorEndpointsNeedTheRole() {
        User student = student();
        get(student, "/api/v1/admin/plans").error(403, "FORBIDDEN");
        post(student, "/api/v1/admin/coupons", body()).error(403, "FORBIDDEN");
        get(student, "/api/v1/mentor/doubts").error(403, "FORBIDDEN");
        get(null, "/api/v1/admin/plans").error(401, "UNAUTHORIZED");
        get(admin, "/api/v1/admin/plans").expect(200);
        get(superAdmin, "/api/v1/admin/plans").expect(200);
        get(mentor(), "/api/v1/mentor/doubts").expect(200);
    }

    @Test
    void corsAllowsOnlyTheFrontend() {
        // "Origin" is sent by the browser; a foreign one is refused before the request is handled.
        assertThat(rawWithOrigin("http://localhost:3000")).isEqualTo(200);
        assertThat(rawWithOrigin("https://evil.test")).isEqualTo(403);
    }

    private int rawWithOrigin(String origin) {
        return raw("GET", "/api/v1/plans", "", Map.of("Origin", origin)).status();
    }

    @Test
    void adminWritesAreAudited() {
        User auditor = new User("Auditor", "ADMIN");
        post(auditor, "/api/v1/admin/announcements", body("title", "Hi", "message", "Hello")).expect(201);
        assertThat(get(admin, "/api/v1/admin/audit-logs?actorId=" + auditor.id()).expect(200).body().toString()).doesNotContain(auditor.id());
        Response log = get(superAdmin, "/api/v1/admin/audit-logs?actorId=" + auditor.id()).expect(200);
        assertThat(log.text("/items/0/action")).isEqualTo("POST /api/v1/admin/announcements");
    }
}
