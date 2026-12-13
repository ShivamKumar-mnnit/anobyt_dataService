package in.anobyt.dataservice.payment;

public record WebhookEvent(String id, Type type, ProviderPayment payment, String refundId) {

    public enum Type {
        PAYMENT_PAID, PAYMENT_FAILED, REFUNDED, IGNORED
    }
}
