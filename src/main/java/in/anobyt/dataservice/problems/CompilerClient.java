package in.anobyt.dataservice.problems;

import in.anobyt.dataservice.config.AppProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

/**
 * Runs code in the existing compiler service (api.anobyt.in). Only judging goes through here. The frontend keeps
 * using that service directly for "Run" and for the interactive terminal (WebSocket).
 */
@Component
public class CompilerClient {

    private final AppProperties.Compiler config;
    private final RestClient client;

    public record RunResult(String status, String stdout, String stderr, Integer exitCode, long executionTimeMs) {
    }

    /** The service is at its limit; try again later. */
    public static class BusyException extends RuntimeException {
    }

    public CompilerClient(AppProperties props, RestClient.Builder builder) {
        this.config = props.compiler();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(40));
        this.client = builder.baseUrl(config.baseUrl()).requestFactory(factory).build();
    }

    public boolean isConfigured() {
        return StringUtils.hasText(config.apiKey());
    }

    public RunResult run(String language, String code, String stdin) {
        try {
            return client.post().uri("/api/v1/compile").header("Authorization", config.apiKey())
                    .body(Map.of("language", language, "code", code, "stdin", stdin == null ? "" : stdin))
                    .retrieve().body(RunResult.class);
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS || e.getStatusCode() == HttpStatus.GATEWAY_TIMEOUT) {
                throw new BusyException();
            }
            throw e;
        }
    }
}
