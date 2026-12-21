package in.anobyt.dataservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String environment,
        ZoneId zone,
        Auth auth,
        Cors cors,
        RateLimit rateLimit,
        Subscription subscription,
        Booking booking,
        Payment payment,
        Mail mail,
        Requests requests,
        Compiler compiler,
        Government government,
        Jobs jobs) {

    public boolean isProduction() {
        return "production".equalsIgnoreCase(environment);
    }

    public record Auth(String issuer, String audience, String jwkSetUri, String baseUrl) {
    }

    public record Requests(boolean adminAccessNeedsPaidPlan) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record RateLimit(int requestsPerMinute) {
    }

    public record Subscription(ProrationPolicy upgradeProration, List<Integer> reminderDays) {
    }

    public enum ProrationPolicy {
        NONE, CREDIT_UNUSED
    }

    public record Booking(Duration cancellationNotice) {
    }

    public record Payment(String provider, Duration checkoutTtl, Razorpay razorpay) {
    }

    public record Razorpay(String baseUrl, String keyId, String keySecret, String webhookSecret) {
    }

    /** {@code enabled}: notifications to students. {@code teamEnabled}: website forms and requests to {@code teamTo}. */
    public record Mail(boolean enabled, String from, String fromName, boolean teamEnabled, String teamTo) {
    }

    public record Compiler(String baseUrl, String apiKey) {
    }

    public record Government(String importKey, String userAgent) {
    }

    public record Jobs(boolean enabled) {
    }
}
