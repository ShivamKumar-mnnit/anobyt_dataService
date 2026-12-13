package in.anobyt.dataservice.payment;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Webhook events that were fully processed. Kept for 90 days so repeated deliveries are skipped. */
@Getter
@AllArgsConstructor
@Document("payment_webhook_events")
public class PaymentWebhookEvent {

    /** provider:eventId */
    @Id
    private String id;
    private String type;
    @Indexed(expireAfter = "90d")
    private Instant processedAt;
}
