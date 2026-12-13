package in.anobyt.dataservice.payment;

import java.util.Map;

/** Adapter for one payment gateway. Adding a gateway means adding one implementation of this interface. */
public interface PaymentProvider {

    /** Lower-case name used in configuration and in the webhook URL. */
    String name();

    /** Key that the browser may see. */
    String publicKey();

    /** Creates the order at the gateway and returns its id. */
    String createOrder(PaymentOrder order);

    /**
     * Checks the signature the checkout returned to the browser, then asks the gateway for the real payment state.
     *
     * @throws in.anobyt.dataservice.exception.ApiException if the signature is wrong
     */
    ProviderPayment verify(PaymentOrder order, String paymentId, String signature);

    /**
     * Checks the webhook signature over the raw body and translates the event.
     *
     * @param headers request headers with lower-case names
     */
    WebhookEvent parseWebhook(byte[] body, Map<String, String> headers);

    /** Refunds the full order amount and returns the refund id. */
    String refund(PaymentOrder order);
}
