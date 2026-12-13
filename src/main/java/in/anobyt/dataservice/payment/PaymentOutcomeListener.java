package in.anobyt.dataservice.payment;

/** Implemented by modules that sell something. All methods may be called more than once for the same order. */
public interface PaymentOutcomeListener {

    boolean supports(String purpose);

    void onPaid(PaymentOrder order);

    void onFailed(PaymentOrder order);

    void onRefunded(PaymentOrder order);
}
