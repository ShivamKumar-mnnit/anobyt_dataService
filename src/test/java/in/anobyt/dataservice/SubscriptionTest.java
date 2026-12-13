package in.anobyt.dataservice;

import com.fasterxml.jackson.databind.JsonNode;
import in.anobyt.dataservice.entitlement.Entitlement;
import in.anobyt.dataservice.payment.PaymentOrder;
import in.anobyt.dataservice.payment.PaymentService;
import in.anobyt.dataservice.subscription.Subscription;
import in.anobyt.dataservice.subscription.SubscriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SubscriptionTest extends ApiTest {

    @Autowired
    SubscriptionService subscriptions;
    @Autowired
    PaymentService payments;

    @BeforeEach
    void prices() {
        pricePlans();
    }

    private Response checkout(User user, String plan, String coupon) {
        return post(user, "/api/v1/subscriptions", body("plan", plan, "categoryCode", "COLLEGE", "couponCode", coupon));
    }

    private boolean allowed(User user, String feature) {
        return get(user, "/api/v1/entitlements/check/" + feature).expect(200).body().path("allowed").asBoolean();
    }

    /** Moves a subscription into the past by the given time. */
    private void age(User user, Duration by) {
        for (Subscription s : mongo.find(Query.query(Criteria.where("userId").is(user.id()).and("status").is("ACTIVE")), Subscription.class)) {
            Update update = new Update().set("startsAt", s.getStartsAt().minus(by)).set("endsAt", s.getEndsAt().minus(by));
            mongo.updateFirst(Query.query(Criteria.where("id").is(s.getId())), update, Subscription.class);
            mongo.updateMulti(Query.query(Criteria.where("subscriptionId").is(s.getId())), update, Entitlement.class);
        }
    }

    @Test
    void unpricedPlanCannotBeBought() {
        setPrice("STARTER", 0);
        checkout(student(), "STARTER", null).error(409, "PLAN_NOT_PURCHASABLE");
    }

    @Test
    void subscriptionIsActiveOnlyAfterVerifiedPayment() {
        User user = student();
        Response checkout = checkout(user, "GROWTH", null).expect(201);
        assertThat(checkout.text("/subscription/status")).isEqualTo("PENDING");
        assertThat(checkout.body().at("/payment/amountInMinorUnits").asLong()).isEqualTo(300000);
        assertThat(allowed(user, "MOCK_TESTS")).isFalse();

        post(user, "/api/v1/payments/verify", body("orderId", checkout.text("/payment/orderId"), "paymentId", "pay_x",
                "signature", "forged")).error(400, "INVALID_PAYMENT_SIGNATURE");
        assertThat(allowed(user, "MOCK_TESTS")).isFalse();

        assertThat(pay(user, checkout).expect(200).text("/status")).isEqualTo("PAID");
        Response me = get(user, "/api/v1/subscriptions/me").expect(200);
        assertThat(me.body().path("active").asBoolean()).isTrue();
        assertThat(me.text("/current/planCode")).isEqualTo("GROWTH");
        assertThat(allowed(user, "MOCK_TESTS")).isTrue();
        assertThat(allowed(user, "QUARTERLY_REVIEW")).isFalse();
        assertThat(get(user, "/api/v1/payments/orders/" + checkout.text("/payment/orderId") + "/receipt").expect(200)
                .text("/receiptNumber")).startsWith("ANB-");
        checkout(user, "GROWTH", null).error(409, "ALREADY_SUBSCRIBED");
        assertThat(get(user, "/api/v1/activities/me").text("/items/0/type")).isEqualTo("SUBSCRIPTION_ACTIVATED");
    }

    @Test
    void openCheckoutIsReused() {
        User user = student();
        String first = checkout(user, "GROWTH", null).expect(201).text("/payment/orderId");
        Response second = checkout(user, "GROWTH", null).expect(201);
        assertThat(second.text("/payment/orderId")).isEqualTo(first);
        assertThat(post(user, "/api/v1/payments/orders", body("subscriptionId", second.text("/subscription/id"))).expect(200).text("/orderId")).isEqualTo(first);
    }

    @Test
    void duplicateAndParallelPaymentEventsActivateOnce() {
        User user = student();
        Response checkout = checkout(user, "STARTER", null).expect(201);
        String providerOrder = checkout.text("/payment/providerOrderId");
        String event = UUID.randomUUID().toString();
        assertThat(inParallel(8, () -> webhook(event, "PAYMENT_PAID", providerOrder, "pay_" + event, "500"))).containsOnly(200);
        webhook(event, "PAYMENT_PAID", providerOrder, "pay_" + event, "500").expect(200);
        pay(user, checkout).expect(200);
        Query mine = Query.query(Criteria.where("userId").is(user.id()));
        assertThat(mongo.count(mine, Subscription.class)).isEqualTo(1);
        Subscription s = mongo.findOne(mine, Subscription.class);
        assertThat(Duration.between(s.getStartsAt(), s.getEndsAt()).toDays()).isBetween(28L, 31L);
        JsonNode notifications = get(user, "/api/v1/notifications").body().path("items");
        assertThat(texts(notifications, "type")).containsExactlyInAnyOrder("PAYMENT_CONFIRMED", "SUBSCRIPTION_ACTIVATED");
    }

    @Test
    void webhookRejectsForgedSignatureAndWrongAmount() {
        User user = student();
        Response checkout = checkout(user, "STARTER", null).expect(201);
        raw("POST", "/api/v1/payments/webhooks/mock", "{\"id\":\"1\",\"type\":\"PAYMENT_PAID\"}", Map.of("X-Mock-Signature", "forged"))
                .error(400, "INVALID_WEBHOOK_SIGNATURE");
        webhook(UUID.randomUUID().toString(), "PAYMENT_PAID", checkout.text("/payment/providerOrderId"), "pay_low", "1")
                .error(400, "PAYMENT_MISMATCH");
        assertThat(get(user, "/api/v1/subscriptions/me").body().path("active").asBoolean()).isFalse();
        raw("POST", "/api/v1/payments/webhooks/unknown", "{}", Map.of()).error(404, "UNKNOWN_PROVIDER");
    }

    @Test
    void failedPaymentCanBeRetried() {
        User user = student();
        Response checkout = checkout(user, "STARTER", null).expect(201);
        webhook(UUID.randomUUID().toString(), "PAYMENT_FAILED", checkout.text("/payment/providerOrderId"), "pay_" + UUID.randomUUID(), "500").expect(200);
        String id = checkout.text("/subscription/id");
        assertThat(get(user, "/api/v1/subscriptions/" + id).text("/status")).isEqualTo("PAYMENT_FAILED");
        pay(user, checkout).expect(200);
        assertThat(get(user, "/api/v1/subscriptions/" + id).text("/status")).isEqualTo("ACTIVE");
    }

    @Test
    void paidOrderIsFulfilledByTheRepairJob() {
        User user = student();
        Response checkout = checkout(user, "STARTER", null).expect(201);
        // The server stopped right after the order was marked as paid.
        mongo.updateFirst(Query.query(Criteria.where("id").is(checkout.text("/payment/orderId"))),
                new Update().set("status", "PAID").set("paidAt", Instant.now().minusSeconds(120)), PaymentOrder.class);
        payments.retryUnfulfilled();
        assertThat(get(user, "/api/v1/subscriptions/me").body().path("active").asBoolean()).isTrue();
    }

    @Test
    void couponsAreValidatedAndCountedWhenPaid() {
        String code = "HALF" + System.nanoTime();
        post(admin, "/api/v1/admin/coupons", body("code", code, "type", "PERCENT", "value", 50, "planCodes", List.of("GROWTH"), "maxRedemptions", 1)).expect(201);
        post(admin, "/api/v1/admin/coupons", body("code", "BAD" + System.nanoTime(), "type", "PERCENT", "value", 150)).error(400, "INVALID_PERCENTAGE");
        User user = student();
        checkout(user, "STARTER", code).error(400, "COUPON_NOT_APPLICABLE");
        checkout(user, "GROWTH", "NOPE").error(400, "COUPON_INVALID");
        Response checkout = checkout(user, "GROWTH", code.toLowerCase()).expect(201);
        assertThat(checkout.body().at("/quote/total").asDouble()).isEqualTo(1500);
        pay(user, checkout).expect(200);
        checkout(student(), "GROWTH", code).error(400, "COUPON_EXHAUSTED");
    }

    @Test
    void fullyDiscountedCheckoutIsActiveImmediately() {
        String code = "FREE" + System.nanoTime();
        post(admin, "/api/v1/admin/coupons", body("code", code, "type", "PERCENT", "value", 100)).expect(201);
        Response checkout = checkout(student(), "GROWTH", code).expect(201);
        assertThat(checkout.text("/subscription/status")).isEqualTo("ACTIVE");
        assertThat(checkout.body().has("payment")).isFalse();
    }

    @Test
    void renewalStartsWhenTheCurrentPeriodEnds() {
        User user = subscriber("STARTER", "COLLEGE");
        pay(user, post(user, "/api/v1/subscriptions/renew", body()).expect(201)).expect(200);
        JsonNode me = get(user, "/api/v1/subscriptions/me").body();
        assertThat(me.at("/upcoming/startsAt").asText()).isEqualTo(me.at("/current/endsAt").asText());
        assertThat(me.at("/upcoming/type").asText()).isEqualTo("RENEWAL");
        post(student(), "/api/v1/subscriptions/renew", body()).error(409, "NOTHING_TO_RENEW");
    }

    @Test
    void upgradeCreditsTheUnusedPartAndReplacesTheOldPlan() {
        User user = subscriber("GROWTH", "COLLEGE");
        age(user, Duration.ofDays(91)); // about half of six months
        post(user, "/api/v1/subscriptions/upgrade", body("plan", "STARTER")).error(409, "NOT_AN_UPGRADE");
        Response checkout = post(user, "/api/v1/subscriptions/upgrade", body("plan", "ELITE")).expect(201);
        assertThat(checkout.body().at("/quote/upgradeCredit").asDouble()).isBetween(1400.0, 1600.0);
        pay(user, checkout).expect(200);
        assertThat(get(user, "/api/v1/subscriptions/me").text("/current/planCode")).isEqualTo("ELITE");
        JsonNode history = get(user, "/api/v1/subscriptions/history").body().path("items");
        assertThat(texts(history, "status")).containsExactly("ACTIVE", "CANCELLED");
        List<String> keys = texts(get(user, "/api/v1/entitlements/me").body(), "featureKey");
        assertThat(keys).doesNotHaveDuplicates().contains("QUARTERLY_REVIEW");
    }

    @Test
    void anUpgradePaidLateDoesNotGainFreeTime() {
        User user = subscriber("GROWTH", "COLLEGE");
        Response checkout = post(user, "/api/v1/subscriptions/upgrade", body("plan", "ELITE")).expect(201);
        Instant old = Instant.now().minus(Duration.ofDays(60));
        mongo.updateFirst(Query.query(Criteria.where("id").is(checkout.text("/payment/orderId"))),
                new Update().set("createdAt", old).set("expiresAt", old.plusSeconds(1800)), PaymentOrder.class);
        pay(user, checkout).expect(200);
        assertThat(Instant.parse(get(user, "/api/v1/subscriptions/me").text("/current/startsAt"))).isBefore(old.plusSeconds(5));
    }

    @Test
    void expiryEndsAccessEvenBeforeTheJobRuns() {
        User user = subscriber("STARTER", "COLLEGE");
        age(user, Duration.ofDays(40));
        assertThat(get(user, "/api/v1/entitlements/check/MOCK_TESTS").text("/reason")).isEqualTo("NO_ACTIVE_SUBSCRIPTION");
        subscriptions.expireEnded();
        assertThat(get(user, "/api/v1/subscriptions/history").text("/items/0/status")).isEqualTo("EXPIRED");
        assertThat(texts(get(user, "/api/v1/notifications").body().path("items"), "type")).contains("SUBSCRIPTION_EXPIRED");
    }

    @Test
    void expiryReminderIsSentOnce() {
        User user = subscriber("STARTER", "COLLEGE");
        Subscription s = mongo.findOne(Query.query(Criteria.where("userId").is(user.id())), Subscription.class);
        mongo.updateFirst(Query.query(Criteria.where("id").is(s.getId())), new Update().set("endsAt", Instant.now().plus(Duration.ofHours(20))), Subscription.class);
        subscriptions.sendExpiryReminders();
        subscriptions.sendExpiryReminders();
        assertThat(texts(get(user, "/api/v1/notifications").body().path("items"), "type").stream().filter("SUBSCRIPTION_EXPIRING"::equals)).hasSize(1);
    }

    @Test
    void cancellingKeepsAccessUntilTheEnd() {
        User user = subscriber("STARTER", "COLLEGE");
        assertThat(post(user, "/api/v1/subscriptions/cancel", body("reason", "Exam is over")).expect(200).body().path("cancelAtPeriodEnd").asBoolean()).isTrue();
        assertThat(allowed(user, "MOCK_TESTS")).isTrue();
        age(user, Duration.ofDays(40));
        subscriptions.expireEnded();
        assertThat(get(user, "/api/v1/subscriptions/history").text("/items/0/status")).isEqualTo("CANCELLED");
    }

    @Test
    void refundEndsAccess() {
        User user = subscriber("STARTER", "COLLEGE");
        String orderId = get(user, "/api/v1/payments/history").text("/items/0/id");
        String path = "/api/v1/admin/payments/orders/" + orderId + "/refund";
        assertThat(inParallel(4, () -> post(superAdmin, path, body("reason", "Requested")))).containsExactly(200, 409, 409, 409);
        assertThat(allowed(user, "MOCK_TESTS")).isFalse();
        assertThat(get(user, "/api/v1/subscriptions/history").text("/items/0/status")).isEqualTo("REFUNDED");
        assertThat(get(superAdmin, "/api/v1/admin/payments/orders/" + orderId + "/transactions").expect(200).body()).hasSize(2);
    }

    @Test
    void adminCanGrantSuspendAndResume() {
        User user = student();
        put(user, "/api/v1/students/me", body("name", "Asha", "categoryCode", "JEE")).expect(200);
        String id = post(superAdmin, "/api/v1/admin/subscriptions/grant", body("userId", user.id(), "plan", "ELITE", "reason", "Scholarship")).expect(201).text("/id");
        assertThat(allowed(user, "MOCK_TESTS")).isTrue();
        assertThat(get(user, "/api/v1/entitlements/check/RESUME_REVIEW").text("/reason")).isEqualTo("FEATURE_NOT_INCLUDED");
        post(superAdmin, "/api/v1/admin/subscriptions/" + id + "/suspend", body("reason", "Abuse")).expect(200);
        assertThat(allowed(user, "MOCK_TESTS")).isFalse();
        checkout(user, "GROWTH", null).error(409, "SUBSCRIPTION_SUSPENDED");
        post(superAdmin, "/api/v1/admin/subscriptions/" + id + "/resume", body("reason", "Solved")).expect(200);
        assertThat(allowed(user, "MOCK_TESTS")).isTrue();
    }

    @Test
    void priceChangesDoNotAffectExistingSubscriptions() {
        User user = subscriber("STARTER", "COLLEGE");
        setPrice("STARTER", 900);
        assertThat(get(user, "/api/v1/subscriptions/me").body().at("/current/amountPaid").asDouble()).isEqualTo(500);
        assertThat(get(superAdmin, "/api/v1/admin/audit-logs?size=100").body().toString()).contains("PLAN_PRICE_CHANGED");
    }

    @Test
    void paymentDataOfOthersIsNotVisible() {
        User owner = student();
        Response checkout = checkout(owner, "STARTER", null).expect(201);
        User other = student();
        get(other, "/api/v1/subscriptions/" + checkout.text("/subscription/id")).error(404, "SUBSCRIPTION_NOT_FOUND");
        post(other, "/api/v1/payments/verify", body("orderId", checkout.text("/payment/orderId"), "paymentId", "p", "signature", "s")).error(404, "ORDER_NOT_FOUND");
        get(other, "/api/v1/payments/orders/" + checkout.text("/payment/orderId") + "/receipt").error(404, "ORDER_NOT_FOUND");
    }
}
