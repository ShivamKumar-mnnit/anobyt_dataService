package in.anobyt.dataservice.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * Stand-ins for the two other Anobyt services, for tests and local development only:
 * the auth service (JWKS, role change, GET /token to get a signed token) and the compiler service.
 */
public final class FakeServices {

    public static final String ISSUER = "https://auth.test";
    public static final String AUDIENCE = "anobyt-services";
    public static final String COMPILER_KEY = "test-compiler-key";

    private final HttpServer server;
    private final RSAKey key;
    private final ObjectMapper json = new ObjectMapper();
    /** Roles changed through the role endpoint, by user id. */
    public final Map<String, String> changedRoles = new ConcurrentHashMap<>();
    public volatile boolean roleChangeFails;

    public FakeServices(int port) {
        try {
            key = new RSAKeyGenerator(2048).keyID("test-key").generate();
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        } catch (JOSEException | IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/.well-known/jwks.json", ex -> respond(ex, 200, new JWKSet(key.toPublicJWK()).toString()));
        server.createContext("/token", this::token);
        server.createContext("/api/v1/admin/users/", this::changeRole);
        server.createContext("/api/v1/compile", this::compile);
        server.setExecutor(Executors.newCachedThreadPool(r -> {
            Thread thread = new Thread(r);
            thread.setDaemon(true);
            return thread;
        }));
        server.start();
    }

    public String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    public String token(String userId, String name, String role) {
        return token(key, userId, name, role, ISSUER, AUDIENCE, "access", Instant.now().plusSeconds(86_400));
    }

    /** Same claims as the real Machine Token Service. */
    public static String token(RSAKey key, String userId, String name, String role, String issuer, String audience,
                               String tokenUse, Instant expiresAt) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder().issuer(issuer).subject(userId).audience(audience)
                .issueTime(Date.from(expiresAt.minusSeconds(90_000))).expirationTime(Date.from(expiresAt))
                .jwtID(UUID.randomUUID().toString()).claim("email", name.toLowerCase().replace(' ', '.') + "@example.com")
                .claim("name", name).claim("roles", List.of(role)).claim("token_use", tokenUse).build();
        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(key));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    public RSAKey key() {
        return key;
    }

    /** GET /token?role=USER|ADMIN|SUPER_ADMIN&name=Asha%20Verma */
    private void token(HttpExchange ex) throws IOException {
        String role = "USER";
        String name = null;
        String query = ex.getRequestURI().getQuery();
        for (String pair : query == null ? new String[0] : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv[0].equals("role")) {
                role = kv[1];
            } else if (kv[0].equals("name")) {
                name = kv[1];
            }
        }
        name = name == null ? "Test " + role.replace('_', ' ') : name;
        String userId = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)).toString();
        respond(ex, 200, json.writeValueAsString(Map.of("accessToken", token(userId, name, role), "userId", userId)));
    }

    private void changeRole(HttpExchange ex) throws IOException {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        JsonNode body = json.readTree(ex.getRequestBody());
        try {
            List<String> roles = SignedJWT.parse(auth.substring(7)).getJWTClaimsSet().getStringListClaim("roles");
            if (roleChangeFails || !ex.getRequestMethod().equals("PUT") || !roles.contains("SUPER_ADMIN")) {
                respond(ex, 403, "{}");
                return;
            }
        } catch (java.text.ParseException e) {
            respond(ex, 401, "{}");
            return;
        }
        String userId = ex.getRequestURI().getPath().split("/")[5];
        changedRoles.put(userId, body.path("role").asText());
        respond(ex, 200, "{}");
    }

    /** Does not run code: prints the input, or fails if the code contains "crash". "wrong" prints something else. */
    private void compile(HttpExchange ex) throws IOException {
        if (!COMPILER_KEY.equals(ex.getRequestHeaders().getFirst("Authorization"))) {
            respond(ex, 401, "{\"error\":\"Missing or invalid API key\"}");
            return;
        }
        JsonNode body = json.readTree(ex.getRequestBody());
        String code = body.path("code").asText();
        boolean crash = code.contains("crash");
        String stdout = crash ? "" : code.contains("wrong") ? "wrong\n" : body.path("stdin").asText() + "\n";
        respond(ex, 200, json.writeValueAsString(Map.of("status", crash ? "ERROR" : "SUCCESS", "stdout", stdout,
                "stderr", crash ? "Traceback: crash" : "", "exitCode", crash ? 1 : 0, "executionTimeMs", 12)));
    }

    private static void respond(HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
