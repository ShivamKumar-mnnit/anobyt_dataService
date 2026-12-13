package in.anobyt.dataservice.payment;

import in.anobyt.dataservice.audit.AuditService;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.payment.PaymentOrder.Status;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Orders, verification, webhooks and refunds. An order becomes PAID only through {@link #markPaid}, which needs a
 * payment confirmed by the provider for exactly the ordered amount. Browser callback and webhook may arrive in any
 * order, repeatedly or in parallel.
 */
@Slf4j
@Service
public class PaymentService {

    private static final String FREE = "free";

    private final MongoTemplate mongo;
    private final AppProperties props;
    private final NotificationService notifications;
    private final AuditService auditService;
    private final List<PaymentProvider> providers;
    private final ObjectProvider<PaymentOutcomeListener> listeners;

    public PaymentService(MongoTemplate mongo, AppProperties props, NotificationService notifications,
                          AuditService auditService, List<PaymentProvider> providers,
                          ObjectProvider<PaymentOutcomeListener> listeners) {
        this.mongo = mongo;
        this.props = props;
        this.notifications = notifications;
        this.auditService = auditService;
        this.providers = providers;
        this.listeners = listeners;
    }

    public record NewOrder(String userId, String customerName, String customerEmail, String purpose, String referenceId,
                           String description, BigDecimal listAmount, BigDecimal discountAmount, BigDecimal creditAmount,
                           String couponCode, BigDecimal amount, String currency) {
    }

    /** orderId is our order id; paymentId and signature come from the provider's checkout callback. */
    public record VerifyRequest(@NotBlank String orderId, @NotBlank String paymentId, @NotBlank String signature) {
    }

    public record Receipt(String receiptNumber, String orderId, String description, String customerName,
                          String customerEmail, BigDecimal listAmount, BigDecimal discountAmount, BigDecimal creditAmount,
                          String couponCode, BigDecimal amountPaid, String currency, String provider, String paymentId,
                          Instant paidAt, Status status) {
    }

    // ---- orders ---------------------------------------------------------------------------------------

    public PaymentOrder createOrder(NewOrder request) {
        boolean free = request.amount().signum() == 0;
        PaymentProvider provider = free ? null : activeProvider();
        PaymentOrder order = new PaymentOrder();
        order.setUserId(request.userId());
        order.setCustomerName(request.customerName());
        order.setCustomerEmail(request.customerEmail());
        order.setPurpose(request.purpose());
        order.setReferenceId(request.referenceId());
        order.setDescription(request.description());
        order.setListAmount(request.listAmount());
        order.setDiscountAmount(request.discountAmount());
        order.setCreditAmount(request.creditAmount());
        order.setCouponCode(request.couponCode());
        order.setAmount(request.amount());
        order.setCurrency(request.currency());
        order.setProvider(free ? FREE : provider.name());
        order.setStatus(Status.CREATED);
        order.setExpiresAt(Instant.now().plus(props.payment().checkoutTtl()));
        order = mongo.insert(order);
        if (free) {
            return order;
        }
        try {
            order.setProviderOrderId(provider.createOrder(order));
            return mongo.save(order);
        } catch (ApiException e) {
            order.setStatus(Status.FAILED);
            order.setFailureReason("Order could not be created at the provider");
            mongo.save(order);
            throw e;
        }
    }

    /** For orders fully covered by discounts or credit: there is nothing to verify. */
    public void settleFreeOrder(PaymentOrder order) {
        if (order.getAmount().signum() != 0) {
            throw new IllegalStateException("Order " + order.getId() + " is not free");
        }
        PaymentOrder paid = changeStatus(order.getId(), List.of(Status.CREATED),
                new Update().set("status", Status.PAID).set("paidAt", Instant.now()));
        if (paid != null) {
            fulfil(paid);
        }
    }

    public Optional<PaymentOrder> findOpenOrder(String orderId) {
        return Optional.ofNullable(mongo.findById(orderId, PaymentOrder.class))
                .filter(o -> (o.getStatus() == Status.CREATED || o.getStatus() == Status.FAILED)
                        && o.getProviderOrderId() != null && Instant.now().isBefore(o.getExpiresAt()));
    }

    public PaymentCheckout checkoutDetails(PaymentOrder o) {
        return new PaymentCheckout(o.getId(), o.getProvider(), o.getProviderOrderId(), provider(o.getProvider()).publicKey(),
                o.getAmount(), Money.toMinorUnits(o.getAmount()), o.getCurrency(), o.getDescription(),
                o.getCustomerName(), o.getCustomerEmail(), o.getExpiresAt());
    }

    public PageResponse<PaymentOrder> history(String userId, int page, int size) {
        return PageResponse.find(mongo, Query.query(Criteria.where("userId").is(userId)), PaymentOrder.class, page, size,
                Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public Receipt receipt(String userId, String orderId) {
        PaymentOrder o = requireOwnOrder(userId, orderId);
        if (o.getPaidAt() == null) {
            throw ApiException.conflict("NOT_PAID", "There is no receipt because this order has not been paid");
        }
        String number = "ANB-" + o.getPaidAt().atZone(props.zone()).getYear() + "-"
                + o.getId().substring(Math.max(0, o.getId().length() - 10)).toUpperCase(java.util.Locale.ROOT);
        return new Receipt(number, o.getId(), o.getDescription(), o.getCustomerName(), o.getCustomerEmail(),
                o.getListAmount(), o.getDiscountAmount(), o.getCreditAmount(), o.getCouponCode(), o.getAmount(),
                o.getCurrency(), o.getProvider(), o.getProviderPaymentId(), o.getPaidAt(), o.getStatus());
    }

    // ---- payment results ------------------------------------------------------------------------------

    /** Called by the browser after checkout. The result is PAID, or CREATED while the provider is still processing. */
    public PaymentOrder verify(String userId, VerifyRequest request) {
        PaymentOrder order = requireOwnOrder(userId, request.orderId());
        if (order.getProviderOrderId() == null) {
            throw ApiException.conflict("NOT_PAYABLE", "This order has nothing to pay");
        }
        handlePayment(order, provider(order.getProvider()).verify(order, request.paymentId(), request.signature()));
        return requireOwnOrder(userId, request.orderId());
    }

    public void handleWebhook(String providerName, byte[] body, Map<String, String> headers) {
        WebhookEvent event = provider(providerName).parseWebhook(body, headers);
        String eventKey = providerName + ":" + event.id();
        if (event.type() == WebhookEvent.Type.IGNORED || mongo.exists(byId(eventKey), PaymentWebhookEvent.class)) {
            return;
        }
        PaymentOrder order = mongo.findOne(Query.query(Criteria.where("provider").is(providerName)
                .and("providerOrderId").is(event.payment().providerOrderId())), PaymentOrder.class);
        if (order == null) {
            log.warn("Webhook {} refers to unknown order {}", eventKey, event.payment().providerOrderId());
            return;
        }
        if (event.type() == WebhookEvent.Type.REFUNDED) {
            completeRefund(order.getId(), event.refundId());
        } else {
            handlePayment(order, event.payment());
        }
        // Recorded last: if processing failed above, the provider's retry is processed again.
        mongo.save(new PaymentWebhookEvent(eventKey, event.type().name(), Instant.now()));
    }

    private void handlePayment(PaymentOrder order, ProviderPayment payment) {
        if (!order.getProviderOrderId().equals(payment.providerOrderId())) {
            throw ApiException.badRequest("PAYMENT_MISMATCH", "The payment belongs to another order");
        }
        switch (payment.status()) {
            case PAID -> markPaid(order, payment);
            case FAILED -> markFailed(order, payment);
            default -> log.info("Payment {} for order {} is {}", payment.paymentId(), order.getId(), payment.status());
        }
    }

    private void markPaid(PaymentOrder order, ProviderPayment payment) {
        if (payment.amount().compareTo(order.getAmount()) != 0 || !order.getCurrency().equals(payment.currency())) {
            log.error("Payment {} is {} {} but order {} is {} {}", payment.paymentId(), payment.amount(), payment.currency(),
                    order.getId(), order.getAmount(), order.getCurrency());
            throw ApiException.badRequest("PAYMENT_MISMATCH", "The paid amount does not match the order");
        }
        recordTransaction(order, PaymentTransaction.Type.PAYMENT, payment.paymentId(), payment);
        PaymentOrder paid = changeStatus(order.getId(), List.of(Status.CREATED, Status.FAILED),
                new Update().set("status", Status.PAID).set("paidAt", Instant.now())
                        .set("providerPaymentId", payment.paymentId()).unset("failureReason"));
        if (paid != null) {
            notifications.sendOnce("paid:" + paid.getId(), paid.getUserId(), NotificationType.PAYMENT_CONFIRMED,
                    "Payment received", "We received " + paid.getCurrency() + " " + paid.getAmount().toPlainString()
                            + " for " + paid.getDescription() + ".", paid.getId());
        } else {
            paid = mongo.findById(order.getId(), PaymentOrder.class);
        }
        if (paid != null && paid.getStatus() == Status.PAID) {
            fulfil(paid);
        }
    }

    private void markFailed(PaymentOrder order, ProviderPayment payment) {
        recordTransaction(order, PaymentTransaction.Type.PAYMENT, payment.paymentId(), payment);
        PaymentOrder failed = changeStatus(order.getId(), List.of(Status.CREATED),
                new Update().set("status", Status.FAILED).set("failureReason", payment.failureReason()));
        if (failed != null) {
            listener(failed).onFailed(failed);
        }
    }

    private void fulfil(PaymentOrder order) {
        if (order.getFulfilledAt() == null) {
            listener(order).onPaid(order);
            mongo.updateFirst(byId(order.getId()), new Update().set("fulfilledAt", Instant.now()), PaymentOrder.class);
        }
    }

    /** Repairs orders that were paid but not fulfilled, e.g. because the server stopped in between. */
    public void retryUnfulfilled() {
        Instant now = Instant.now();
        for (PaymentOrder order : mongo.find(Query.query(Criteria.where("status").is(Status.PAID)
                .and("paidAt").gt(now.minus(Duration.ofDays(30))).lt(now.minus(Duration.ofMinutes(1)))
                .and("fulfilledAt").is(null)).limit(100), PaymentOrder.class)) {
            try {
                fulfil(order);
                log.warn("Order {} was fulfilled by the retry job", order.getId());
            } catch (RuntimeException e) {
                log.error("Order {} is paid but could not be fulfilled", order.getId(), e);
            }
        }
    }

    // ---- refunds --------------------------------------------------------------------------------------

    /** Full refund. The status change to REFUNDING makes sure only one request reaches the provider. */
    public PaymentOrder refund(String orderId, String reason) {
        PaymentOrder order = require(orderId);
        if (FREE.equals(order.getProvider())) {
            throw ApiException.conflict("NOTHING_TO_REFUND", "This order was free");
        }
        PaymentOrder claimed = changeStatus(orderId, List.of(Status.PAID), new Update().set("status", Status.REFUNDING));
        if (claimed == null) {
            throw ApiException.conflict("INVALID_STATUS", "Only paid orders can be refunded");
        }
        String refundId;
        try {
            refundId = provider(order.getProvider()).refund(claimed);
        } catch (RuntimeException e) {
            changeStatus(orderId, List.of(Status.REFUNDING), new Update().set("status", Status.PAID));
            throw e;
        }
        auditService.record("PAYMENT_REFUNDED", Map.of("orderId", orderId, "amount", order.getAmount().toPlainString(),
                "reason", reason));
        completeRefund(orderId, refundId);
        return require(orderId);
    }

    private void completeRefund(String orderId, String refundId) {
        PaymentOrder refunded = changeStatus(orderId, List.of(Status.PAID, Status.REFUNDING),
                new Update().set("status", Status.REFUNDED).set("refundedAt", Instant.now()));
        PaymentOrder order = refunded != null ? refunded : require(orderId);
        if (order.getStatus() != Status.REFUNDED) {
            return;
        }
        listener(order).onRefunded(order);
        if (refunded != null) {
            recordTransaction(order, PaymentTransaction.Type.REFUND, refundId, new ProviderPayment(refundId,
                    order.getProviderOrderId(), ProviderPayment.Status.REFUNDED, order.getAmount(), order.getCurrency(), null, null));
            notifications.sendOnce("refunded:" + orderId, order.getUserId(), NotificationType.PAYMENT_REFUNDED,
                    "Refund issued", "We refunded " + order.getCurrency() + " " + order.getAmount().toPlainString()
                            + ". Banks usually need a few working days to credit it.", orderId);
        }
    }

    // ---- helpers --------------------------------------------------------------------------------------

    public PaymentOrder requireOwnOrder(String userId, String orderId) {
        PaymentOrder order = require(orderId);
        if (!order.getUserId().equals(userId)) {
            throw ApiException.notFound("ORDER_NOT_FOUND", "Payment order not found");
        }
        return order;
    }

    private PaymentOrder require(String orderId) {
        PaymentOrder order = mongo.findById(orderId, PaymentOrder.class);
        if (order == null) {
            throw ApiException.notFound("ORDER_NOT_FOUND", "Payment order not found");
        }
        return order;
    }

    private void recordTransaction(PaymentOrder order, PaymentTransaction.Type type, String reference, ProviderPayment payment) {
        Query key = Query.query(Criteria.where("provider").is(order.getProvider())
                .and("providerReference").is(reference).and("type").is(type));
        Update update = new Update().set("status", payment.status()).set("method", payment.method())
                .set("failureReason", payment.failureReason()).set("updatedAt", Instant.now())
                .setOnInsert("orderId", order.getId()).setOnInsert("userId", order.getUserId())
                .setOnInsert("amount", new org.bson.types.Decimal128(payment.amount()))
                .setOnInsert("currency", payment.currency()).setOnInsert("createdAt", Instant.now());
        try {
            mongo.upsert(key, update, PaymentTransaction.class);
        } catch (DuplicateKeyException parallelDelivery) {
            mongo.updateFirst(key, update, PaymentTransaction.class);
        }
    }

    private PaymentOrder changeStatus(String orderId, List<Status> from, Update update) {
        return mongo.findAndModify(Query.query(Criteria.where("id").is(orderId).and("status").in(from)), update,
                FindAndModifyOptions.options().returnNew(true), PaymentOrder.class);
    }

    private PaymentOutcomeListener listener(PaymentOrder order) {
        return listeners.stream().filter(l -> l.supports(order.getPurpose())).findFirst()
                .orElseThrow(() -> new IllegalStateException("No listener for purpose " + order.getPurpose()));
    }

    private PaymentProvider activeProvider() {
        return providers.stream().filter(p -> p.name().equalsIgnoreCase(props.payment().provider())).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENTS_UNAVAILABLE",
                        "Online payment is not available yet"));
    }

    private PaymentProvider provider(String name) {
        return providers.stream().filter(p -> p.name().equals(name)).findFirst()
                .orElseThrow(() -> ApiException.notFound("UNKNOWN_PROVIDER", "Unknown payment provider"));
    }

    private static Query byId(String id) {
        return Query.query(Criteria.where("_id").is(id));
    }
}
