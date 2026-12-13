package in.anobyt.dataservice.subscription;

import in.anobyt.dataservice.payment.PaymentCheckout;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class SubscriptionDtos {

    private SubscriptionDtos() {
    }

    /** {@code plan} is a plan id or code. Prices are always computed by the server. */
    public record CheckoutRequest(@NotBlank String plan, String categoryCode, String couponCode) {
    }

    /** Without a plan, the current (or last) plan is renewed. */
    public record RenewRequest(String plan, String couponCode) {
    }

    public record UpgradeRequest(@NotBlank String plan, String couponCode) {
    }

    public record QuoteRequest(@NotBlank String plan, Subscription.Type type, String couponCode) {
    }

    public record CancelRequest(@Size(max = 500) String reason) {
    }

    public record GrantRequest(@NotBlank String userId, @NotBlank String plan, @Min(1) @Max(60) Integer durationMonths,
                               @NotBlank @Size(max = 500) String reason) {
    }

    public record ReasonRequest(@NotBlank @Size(max = 500) String reason) {
    }

    public record Quote(String planCode, String planName, Subscription.Type type, BigDecimal price,
                        BigDecimal planDiscount, String couponCode, BigDecimal couponDiscount, BigDecimal upgradeCredit,
                        BigDecimal total, String currency) {
    }

    public record SubscriptionView(String id, String planCode, String planName, int tier, int durationMonths,
                                   String categoryCode, Subscription.Type type, Subscription.Status status,
                                   Instant startsAt, Instant endsAt, Long daysRemaining, boolean cancelAtPeriodEnd,
                                   BigDecimal amountPaid, String currency, String couponCode, String paymentOrderId,
                                   Instant createdAt) {

        public static SubscriptionView of(Subscription s) {
            Long days = s.getStatus() == Subscription.Status.ACTIVE && s.getEndsAt() != null
                    ? Math.max(0, java.time.Duration.between(Instant.now(), s.getEndsAt()).toDays()) : null;
            return new SubscriptionView(s.getId(), s.getPlanCode(), s.getPlanName(), s.getTier(), s.getDurationMonths(),
                    s.getCategoryCode(), s.getType(), s.getStatus(), s.getStartsAt(), s.getEndsAt(), days,
                    s.isCancelAtPeriodEnd(), s.getAmountPaid(), s.getCurrency(), s.getCouponCode(), s.getPaymentOrderId(),
                    s.getCreatedAt());
        }
    }

    /** {@code upcoming} is a renewal that starts when the current subscription ends. */
    public record CurrentSubscription(boolean active, SubscriptionView current, SubscriptionView upcoming) {
    }

    /** {@code payment} is absent when nothing had to be paid and the subscription is already active. */
    public record CheckoutResponse(SubscriptionView subscription, Quote quote, PaymentCheckout payment) {
    }
}
