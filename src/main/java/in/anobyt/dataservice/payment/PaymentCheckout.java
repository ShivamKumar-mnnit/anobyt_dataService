package in.anobyt.dataservice.payment;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * What the frontend needs to open the provider's checkout. For Razorpay: key = publicKey,
 * order_id = providerOrderId, amount = amountInMinorUnits (paise).
 */
public record PaymentCheckout(String orderId, String provider, String providerOrderId, String publicKey,
                              BigDecimal amount, long amountInMinorUnits, String currency, String description,
                              String customerName, String customerEmail, Instant expiresAt) {
}
