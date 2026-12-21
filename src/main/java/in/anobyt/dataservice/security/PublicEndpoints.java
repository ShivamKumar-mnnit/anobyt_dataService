package in.anobyt.dataservice.security;

import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.ArrayList;
import java.util.List;

/** Endpoints that never require an access token. */
public final class PublicEndpoints {

    private static final String[] PUBLIC_GET = {
            "/api/v1/content/**",
            "/api/v1/plans",
            "/api/v1/plans/**",
            "/api/v1/categories",
            "/api/v1/learning-tracks",
            "/api/v1/mentors",
            "/api/v1/mentors/*",
            "/api/v1/government/jobs",
            "/api/v1/government/jobs/*",
            "/api/v1/government/results",
            "/api/v1/government/results/*",
            "/api/v1/government/latest-updates",
            "/actuator/health",
            "/actuator/health/**",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs",
            "/v3/api-docs/**"
    };

    public static final RequestMatcher MATCHER = build();

    private PublicEndpoints() {
    }

    private static RequestMatcher build() {
        var paths = PathPatternRequestMatcher.withDefaults();
        List<RequestMatcher> matchers = new ArrayList<>();
        for (String path : PUBLIC_GET) {
            matchers.add(paths.matcher(HttpMethod.GET, path));
        }
        // Authenticated by the payment provider's signature instead of a token.
        matchers.add(paths.matcher(HttpMethod.POST, "/api/v1/payments/webhooks/*"));
        // Website forms; limited per address in ContactController.
        matchers.add(paths.matcher(HttpMethod.POST, "/api/v1/contact"));
        // Authenticated by the import key.
        matchers.add(paths.matcher(HttpMethod.POST, "/api/v1/government/import"));
        matchers.add(paths.matcher("/error"));
        return new OrRequestMatcher(matchers);
    }
}
