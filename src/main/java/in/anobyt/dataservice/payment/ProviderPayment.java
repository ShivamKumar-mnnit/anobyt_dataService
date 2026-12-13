package in.anobyt.dataservice.payment;

import java.math.BigDecimal;

/** A payment as reported by the provider itself (never by the browser). */
public record ProviderPayment(String paymentId, String providerOrderId, Status status, BigDecimal amount,
                              String currency, String method, String failureReason) {

    public enum Status {
        PAID, PENDING, FAILED, REFUNDED
    }
}
