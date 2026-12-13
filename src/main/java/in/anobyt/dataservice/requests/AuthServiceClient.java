package in.anobyt.dataservice.requests;

import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Map;

/**
 * Changes a user's role in the Machine Token Service, which owns roles. The call carries the super admin's own access
 * token, so that service checks the permission itself and no shared secret is needed.
 */
@Slf4j
@Component
public class AuthServiceClient {

    private final RestClient client;

    public AuthServiceClient(AppProperties props, RestClient.Builder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.client = builder.baseUrl(props.auth().baseUrl()).requestFactory(factory).build();
    }

    public void makeAdmin(String userId, String superAdminToken) {
        try {
            client.put().uri("/api/v1/admin/users/{id}/role", userId)
                    .headers(h -> h.setBearerAuth(superAdminToken))
                    .body(Map.of("role", "ADMIN"))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            log.error("Could not change the role of user {} in the auth service: {}", userId, e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AUTH_SERVICE_ERROR",
                    "The auth service did not accept the role change. The request is still pending");
        }
    }
}
