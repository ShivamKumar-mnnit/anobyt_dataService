package in.anobyt.dataservice.government.source;

import in.anobyt.dataservice.config.AppProperties;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.zip.GZIPInputStream;

/** Downloads public pages under its own name. A refusal (403, 429 ...) is reported, never worked around. */
@Component
public class SourceClient {

    private static final int MAX_BYTES = 15 * 1024 * 1024;
    private static final int ATTEMPTS = 2;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private final String userAgent;

    public SourceClient(AppProperties props) {
        this.userAgent = props.government().userAgent();
    }

    public String get(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(25))
                .header("User-Agent", userAgent).header("Accept-Encoding", "gzip").GET().build();
        String host = request.uri().getHost();
        String problem = null;
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
                try (InputStream body = response.body()) {
                    int status = response.statusCode();
                    if (status == 200) {
                        return text(body);
                    }
                    problem = host + " answered with HTTP " + status;
                    if (status < 500) {
                        if (status == 401 || status == 403 || status == 429) {
                            problem += " (it refuses requests from this server)";
                        }
                        throw new SourceException(problem);
                    }
                }
            } catch (IOException e) {
                problem = host + " could not be reached: " + e.getClass().getSimpleName();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new SourceException("The import was interrupted");
            }
        }
        throw new SourceException(problem);
    }

    private static String text(InputStream body) throws IOException {
        byte[] bytes = limited(body);
        // Some sites send gzip without being asked, so the content decides.
        if (bytes.length > 2 && (bytes[0] & 0xff) == 0x1f && (bytes[1] & 0xff) == 0x8b) {
            bytes = limited(new GZIPInputStream(new ByteArrayInputStream(bytes)));
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static byte[] limited(InputStream in) throws IOException {
        byte[] bytes = in.readNBytes(MAX_BYTES + 1);
        if (bytes.length > MAX_BYTES) {
            throw new SourceException("The page is too large");
        }
        return bytes;
    }
}
