package in.anobyt.dataservice.subscription;

import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.audit.AuditService;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.entitlement.EntitlementService;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.payment.PaymentCheckout;
import in.anobyt.dataservice.payment.PaymentOrder;
import in.anobyt.dataservice.payment.PaymentOutcomeListener;
import in.anobyt.dataservice.payment.PaymentService;
import in.anobyt.dataservice.pricing.CouponService;
import in.anobyt.dataservice.pricing.Plan;
import in.anobyt.dataservice.pricing.PlanService;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.StudentProfile;
import in.anobyt.dataservice.student.StudentService;
import in.anobyt.dataservice.subscription.Subscription.Status;
import in.anobyt.dataservice.subscription.Subscription.Type;
import in.anobyt.dataservice.subscription.SubscriptionDtos.CheckoutResponse;
import in.anobyt.dataservice.subscription.SubscriptionDtos.CurrentSubscription;
import in.anobyt.dataservice.subscription.SubscriptionDtos.GrantRequest;
import in.anobyt.dataservice.subscription.SubscriptionDtos.Quote;
import in.anobyt.dataservice.subscription.SubscriptionDtos.SubscriptionView;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Subscription lifecycle. The payment module reports results through {@link PaymentOutcomeListener} and knows
 * nothing about subscriptions, so the provider can change without touching this class.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionService implements PaymentOutcomeListener {

    public static final String PAYMENT_PURPOSE = "SUBSCRIPTION";
    private static final BigDecimal MINIMUM_CHARGE = BigDecimal.ONE;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy");

    private final MongoTemplate mongo;
    private final PlanService planService;
    private final CouponService couponService;
    private final StudentService studentService;
    private final EntitlementService entitlements;
    private final PaymentService paymentService;
    private final NotificationService notifications;
    private final AuditService auditService;
    private final ActivityService activities;
    private final AppProperties props;

    // ---- queries --------------------------------------------------------------------------------------

    public CurrentSubscription current(String userId) {
        Optional<Subscription> current = findCurrent(userId);
        Subscription upcoming = mongo.findOne(Query.query(Criteria.where("userId").is(userId).and("status").is(Status.ACTIVE)
                .and("startsAt").gt(Instant.now())).with(Sort.by("startsAt")), Subscription.class);
        return new CurrentSubscription(current.isPresent(), current.map(SubscriptionView::of).orElse(null),
                upcoming == null ? null : SubscriptionView.of(upcoming));
    }

    public Optional<Subscription> findCurrent(String userId) {
        Instant now = Instant.now();
        return Optional.ofNullable(mongo.findOne(Query.query(Criteria.where("userId").is(userId)
                        .and("status").is(Status.ACTIVE).and("startsAt").lte(now).and("endsAt").gt(now))
                .with(Sort.by(Sort.Direction.DESC, "tier")), Subscription.class));
    }

    /** End of the paid time including renewals already bought. Empty without an active subscription. */
    public Optional<Instant> paidUntil(String userId) {
        return unexpired(userId).stream().map(Subscription::getEndsAt).max(Instant::compareTo);
    }

    public SubscriptionView get(AuthUser user, String id) {
        return SubscriptionView.of(requireOwn(user.id(), id));
    }

    public PageResponse<SubscriptionView> history(String userId, int page, int size) {
        return PageResponse.find(mongo, Query.query(Criteria.where("userId").is(userId)), Subscription.class, page, size,
                Sort.by(Sort.Direction.DESC, "createdAt")).map(SubscriptionView::of);
    }

    // ---- checkout -------------------------------------------------------------------------------------

    public Quote quote(AuthUser user, Type type, String planIdOrCode, String couponCode) {
        Type effective = type == null ? Type.NEW : type;
        if (effective == Type.ADMIN_GRANT) {
            throw ApiException.badRequest("INVALID_TYPE", "type must be NEW, RENEWAL or UPGRADE");
        }
        return price(user.id(), effective, planService.requireActive(planIdOrCode), couponCode);
    }

    public CheckoutResponse checkout(AuthUser user, Type type, String planIdOrCode, String categoryCode, String couponCode) {
        if (mongo.exists(Query.query(Criteria.where("userId").is(user.id()).and("status").is(Status.SUSPENDED)
                .and("endsAt").gt(Instant.now())), Subscription.class)) {
            throw ApiException.conflict("SUBSCRIPTION_SUSPENDED", "Your subscription is suspended. Please contact support");
        }
        Plan plan = choosePlan(user.id(), type, planIdOrCode);
        StudentProfile student = studentService.ensureCategory(user, categoryCode);
        Quote quote = price(user.id(), type, plan, couponCode);

        // A double click or page reload gets the open checkout back instead of a second one.
        Optional<CheckoutResponse> open = findOpenCheckout(user, type, plan, quote);
        if (open.isPresent()) {
            return open.get();
        }

        Subscription subscription = newSubscription(student, plan, type);
        subscription.setCouponCode(quote.couponCode());
        subscription.setAmountPaid(BigDecimal.ZERO);
        subscription.setCreditValue(quote.total().add(quote.upgradeCredit()));
        subscription = mongo.insert(subscription);

        PaymentOrder order;
        try {
            order = paymentService.createOrder(new PaymentService.NewOrder(user.id(), user.name(), user.email(),
                    PAYMENT_PURPOSE, subscription.getId(), plan.getName() + " (" + plan.getDurationMonths() + " months)",
                    quote.price(), quote.planDiscount().add(quote.couponDiscount()), quote.upgradeCredit(),
                    quote.couponCode(), quote.total(), quote.currency()));
        } catch (RuntimeException e) {
            transition(subscription.getId(), List.of(Status.PENDING), new Update().set("status", Status.PAYMENT_FAILED));
            throw e;
        }
        mongo.updateFirst(byId(subscription.getId()), new Update().set("paymentOrderId", order.getId()), Subscription.class);

        if (order.getAmount().signum() == 0) {
            paymentService.settleFreeOrder(order);
            return new CheckoutResponse(get(user, subscription.getId()), quote, null);
        }
        return new CheckoutResponse(get(user, subscription.getId()), quote, paymentService.checkoutDetails(order));
    }

    private Plan choosePlan(String userId, Type type, String planIdOrCode) {
        Optional<Subscription> current = findCurrent(userId);
        Plan plan;
        switch (type) {
            case NEW -> {
                if (current.isPresent()) {
                    throw ApiException.conflict("ALREADY_SUBSCRIBED",
                            "You already have an active subscription. Renew or upgrade it instead");
                }
                plan = planService.requireActive(planIdOrCode);
            }
            case RENEWAL -> {
                Subscription last = current.orElseGet(() -> mongo.findOne(Query.query(Criteria.where("userId").is(userId)
                                .and("status").in(Status.ACTIVE, Status.EXPIRED, Status.CANCELLED))
                        .with(Sort.by(Sort.Direction.DESC, "endsAt")), Subscription.class));
                if (last == null) {
                    throw ApiException.conflict("NOTHING_TO_RENEW", "You have no subscription to renew");
                }
                plan = planService.requireActive(
                        planIdOrCode == null || planIdOrCode.isBlank() ? last.getPlanCode() : planIdOrCode);
            }
            case UPGRADE -> plan = planService.requireActive(planIdOrCode); // tier is checked in price()
            default -> throw ApiException.badRequest("INVALID_TYPE", "Unsupported checkout type");
        }
        return plan;
    }

    private Quote price(String userId, Type type, Plan plan, String couponCode) {
        if (!plan.isPurchasable()) {
            throw ApiException.conflict("PLAN_NOT_PURCHASABLE", "This plan is not available for purchase yet");
        }
        BigDecimal price = plan.getPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal afterPlanDiscount = plan.getEffectivePrice();
        CouponService.Applied coupon = couponService.apply(couponCode, userId, plan.getCode(), afterPlanDiscount);
        BigDecimal total = afterPlanDiscount.subtract(coupon.discount());

        BigDecimal credit = BigDecimal.ZERO.setScale(2);
        if (type == Type.UPGRADE) {
            Subscription current = findCurrent(userId).orElseThrow(() ->
                    ApiException.conflict("NO_ACTIVE_SUBSCRIPTION", "You have no active subscription to upgrade"));
            if (plan.getTier() <= current.getTier()) {
                throw ApiException.conflict("NOT_AN_UPGRADE", "Choose a higher plan than your current one");
            }
            if (props.subscription().upgradeProration() == AppProperties.ProrationPolicy.CREDIT_UNUSED) {
                credit = unexpired(userId).stream().map(s -> unusedValue(s, Instant.now()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add).min(total).setScale(2, RoundingMode.DOWN);
            }
            total = total.subtract(credit);
        }
        if (total.signum() > 0) {
            total = total.max(MINIMUM_CHARGE); // payment providers reject smaller amounts
        }
        return new Quote(plan.getCode(), plan.getName(), type, price, price.subtract(afterPlanDiscount), coupon.code(),
                coupon.discount().setScale(2, RoundingMode.HALF_UP), credit, total.setScale(2, RoundingMode.HALF_UP),
                plan.getCurrency());
    }

    /** Value of the part of a subscription that has not been used yet. */
    static BigDecimal unusedValue(Subscription s, Instant now) {
        if (s.getCreditValue() == null || !now.isBefore(s.getEndsAt())) {
            return BigDecimal.ZERO;
        }
        if (now.isBefore(s.getStartsAt())) {
            return s.getCreditValue();
        }
        long total = Duration.between(s.getStartsAt(), s.getEndsAt()).toSeconds();
        long left = Duration.between(now, s.getEndsAt()).toSeconds();
        return s.getCreditValue().multiply(BigDecimal.valueOf(left)).divide(BigDecimal.valueOf(total), 2, RoundingMode.DOWN);
    }

    private Optional<CheckoutResponse> findOpenCheckout(AuthUser user, Type type, Plan plan, Quote quote) {
        Subscription pending = mongo.findOne(Query.query(Criteria.where("userId").is(user.id())
                        .and("status").is(Status.PENDING).and("type").is(type).and("planCode").is(plan.getCode()))
                .with(Sort.by(Sort.Direction.DESC, "createdAt")), Subscription.class);
        if (pending == null || pending.getPaymentOrderId() == null) {
            return Optional.empty();
        }
        return paymentService.findOpenOrder(pending.getPaymentOrderId())
                .filter(o -> o.getAmount().compareTo(quote.total()) == 0
                        && java.util.Objects.equals(o.getCouponCode(), quote.couponCode()))
                .map(o -> new CheckoutResponse(SubscriptionView.of(pending), quote, paymentService.checkoutDetails(o)));
    }

    /** Payment details of an unfinished checkout, e.g. to retry after the payment window was closed. */
    public PaymentCheckout resumePayment(AuthUser user, String subscriptionId) {
        Subscription s = requireOwn(user.id(), subscriptionId);
        if (s.getStatus() != Status.PENDING && s.getStatus() != Status.PAYMENT_FAILED) {
            throw ApiException.conflict("NOT_PAYABLE", "This subscription is not waiting for a payment");
        }
        return Optional.ofNullable(s.getPaymentOrderId()).flatMap(paymentService::findOpenOrder)
                .map(paymentService::checkoutDetails)
                .orElseThrow(() -> ApiException.conflict("CHECKOUT_EXPIRED", "This checkout has expired. Please start again"));
    }

    // ---- payment results ------------------------------------------------------------------------------

    @Override
    public boolean supports(String purpose) {
        return PAYMENT_PURPOSE.equals(purpose);
    }

    /** Safe to call repeatedly: only one caller changes the status, the remaining steps are idempotent. */
    @Override
    public void onPaid(PaymentOrder order) {
        Subscription pending = mongo.findById(order.getReferenceId(), Subscription.class);
        if (pending == null) {
            throw new IllegalStateException("Paid order " + order.getId() + " refers to a missing subscription");
        }
        if (pending.getStatus() == Status.PENDING || pending.getStatus() == Status.PAYMENT_FAILED) {
            Instant start = startFor(pending, order);
            transition(pending.getId(), List.of(Status.PENDING, Status.PAYMENT_FAILED), new Update()
                    .set("status", Status.ACTIVE).set("amountPaid", toDecimal128(order.getAmount()))
                    .set("startsAt", start).set("endsAt", plusMonths(start, pending.getDurationMonths())));
        }
        Subscription active = mongo.findById(pending.getId(), Subscription.class);
        if (active != null && active.getStatus() == Status.ACTIVE) {
            afterActivation(active);
        }
    }

    private Instant startFor(Subscription s, PaymentOrder order) {
        Instant now = Instant.now();
        if (s.getType() == Type.UPGRADE) {
            // The upgrade credit was calculated at checkout. If the order is paid much later, the time in between
            // counts as used, otherwise an old order could be kept to collect the credit twice.
            return now.isAfter(order.getExpiresAt()) ? order.getCreatedAt() : now;
        }
        // Renewals, and a second purchase paid in parallel, start when the time already paid for is over.
        return paidUntil(s.getUserId()).filter(end -> end.isAfter(now)).orElse(now);
    }

    private void afterActivation(Subscription s) {
        entitlements.grant(s.getUserId(), s.getId(), s.getFeatures(), s.getStartsAt(), s.getEndsAt());
        if (s.getType() == Type.UPGRADE) {
            for (Subscription old : unexpired(s.getUserId())) {
                if (!old.getId().equals(s.getId()) && old.getCreatedAt().isBefore(s.getCreatedAt())) {
                    end(old.getId(), List.of(Status.ACTIVE), Status.CANCELLED, "Upgraded to " + s.getPlanName());
                }
            }
        }
        activities.recordOnce("subscription:" + s.getId(), s.getUserId(), ActivityType.SUBSCRIPTION_ACTIVATED,
                "Subscribed to " + s.getPlanName(), s.getId());
        notifications.sendOnce("activated:" + s.getId(), s.getUserId(), NotificationType.SUBSCRIPTION_ACTIVATED,
                "Your " + s.getPlanName() + " subscription is active",
                "Valid from " + date(s.getStartsAt()) + " to " + date(s.getEndsAt()) + ".", s.getId());
    }

    @Override
    public void onFailed(PaymentOrder order) {
        transition(order.getReferenceId(), List.of(Status.PENDING), new Update().set("status", Status.PAYMENT_FAILED));
    }

    @Override
    public void onRefunded(PaymentOrder order) {
        end(order.getReferenceId(), List.of(Status.ACTIVE, Status.SUSPENDED, Status.EXPIRED, Status.CANCELLED),
                Status.REFUNDED, "Payment refunded");
    }

    // ---- cancellation and administration ---------------------------------------------------------------

    /** Prepaid plans stay usable until the end date; cancelling stops renewal reminders. Refunds are an admin action. */
    public SubscriptionView cancel(AuthUser user, String reason) {
        Subscription current = findCurrent(user.id()).orElseThrow(() ->
                ApiException.conflict("NO_ACTIVE_SUBSCRIPTION", "You have no active subscription"));
        transition(current.getId(), List.of(Status.ACTIVE), new Update().set("cancelAtPeriodEnd", true)
                .set("cancelledAt", Instant.now()).set("cancelReason", reason));
        return get(user, current.getId());
    }

    public SubscriptionView grant(GrantRequest request) {
        StudentProfile student = studentService.require(request.userId());
        if (student.getCategoryCode() == null) {
            throw ApiException.conflict("CATEGORY_REQUIRED", "The student has not chosen a category yet");
        }
        Plan plan = planService.requireActive(request.plan());
        Subscription s = newSubscription(student, plan, Type.ADMIN_GRANT);
        if (request.durationMonths() != null) {
            s.setDurationMonths(request.durationMonths());
        }
        Instant now = Instant.now();
        Instant start = paidUntil(student.getUserId()).filter(end -> end.isAfter(now)).orElse(now);
        s.setStatus(Status.ACTIVE);
        s.setStartsAt(start);
        s.setEndsAt(plusMonths(start, s.getDurationMonths()));
        s = mongo.insert(s);
        afterActivation(s);
        auditService.record("SUBSCRIPTION_GRANTED", Map.of("subscriptionId", s.getId(), "userId", s.getUserId(),
                "plan", s.getPlanCode(), "reason", request.reason()));
        return SubscriptionView.of(s);
    }

    public SubscriptionView suspend(String id, String reason) {
        return adminTransition(id, List.of(Status.ACTIVE), Status.SUSPENDED, false, "SUBSCRIPTION_SUSPENDED", reason);
    }

    public SubscriptionView resume(String id, String reason) {
        return adminTransition(id, List.of(Status.SUSPENDED), Status.ACTIVE, true, "SUBSCRIPTION_RESUMED", reason);
    }

    public SubscriptionView terminate(String id, String reason) {
        if (!end(id, List.of(Status.ACTIVE, Status.SUSPENDED), Status.CANCELLED, reason)) {
            throw ApiException.conflict("INVALID_STATUS", "Only active or suspended subscriptions can be cancelled");
        }
        auditService.record("SUBSCRIPTION_TERMINATED", Map.of("subscriptionId", id, "reason", reason));
        return SubscriptionView.of(require(id));
    }

    private SubscriptionView adminTransition(String id, List<Status> from, Status to, boolean active, String action, String reason) {
        require(id);
        if (!transition(id, from, new Update().set("status", to))) {
            throw ApiException.conflict("INVALID_STATUS", "The subscription must be " + from.get(0) + " for this action");
        }
        entitlements.setActive(id, active);
        auditService.record(action, Map.of("subscriptionId", id, "reason", reason));
        return SubscriptionView.of(require(id));
    }

    // ---- scheduled work -------------------------------------------------------------------------------

    public void expireEnded() {
        for (Subscription s : mongo.find(Query.query(Criteria.where("status").in(Status.ACTIVE, Status.SUSPENDED)
                .and("endsAt").lte(Instant.now())).limit(500), Subscription.class)) {
            Status to = s.isCancelAtPeriodEnd() ? Status.CANCELLED : Status.EXPIRED;
            if (end(s.getId(), List.of(Status.ACTIVE, Status.SUSPENDED), to, s.getCancelReason())
                    && to == Status.EXPIRED && paidUntil(s.getUserId()).isEmpty()) {
                notifications.sendOnce("expired:" + s.getId(), s.getUserId(), NotificationType.SUBSCRIPTION_EXPIRED,
                        "Your " + s.getPlanName() + " subscription has ended",
                        "Your progress is saved. Renew to continue using premium features.", s.getId());
            }
        }
    }

    /** Checkouts that were never paid. A late payment still activates them (see onPaid). */
    public void closeAbandonedCheckouts() {
        mongo.updateMulti(Query.query(Criteria.where("status").is(Status.PENDING)
                        .and("createdAt").lt(Instant.now().minus(Duration.ofDays(1)))),
                new Update().set("status", Status.PAYMENT_FAILED), Subscription.class);
    }

    public void sendExpiryReminders() {
        Instant now = Instant.now();
        for (int days : props.subscription().reminderDays()) {
            Instant until = now.plus(Duration.ofDays(days));
            for (Subscription s : mongo.find(Query.query(Criteria.where("status").is(Status.ACTIVE)
                    .and("cancelAtPeriodEnd").is(false).and("endsAt").gt(until.minus(Duration.ofDays(1))).lte(until)), Subscription.class)) {
                boolean renewed = paidUntil(s.getUserId()).filter(end -> end.isAfter(s.getEndsAt())).isPresent();
                if (!renewed) {
                    notifications.sendOnce("expiring:" + s.getId() + ":" + days, s.getUserId(),
                            NotificationType.SUBSCRIPTION_EXPIRING, "Your " + s.getPlanName() + " subscription ends soon",
                            "It ends on " + date(s.getEndsAt()) + ". Renew now to keep your premium access.", s.getId());
                }
            }
        }
    }

    // ---- helpers --------------------------------------------------------------------------------------

    private Subscription newSubscription(StudentProfile student, Plan plan, Type type) {
        Subscription s = new Subscription();
        s.setUserId(student.getUserId());
        s.setUserName(student.getName());
        s.setUserEmail(student.getEmail());
        s.setCategoryCode(student.getCategoryCode());
        s.setPlanId(plan.getId());
        s.setPlanCode(plan.getCode());
        s.setPlanName(plan.getName());
        s.setTier(plan.getTier());
        s.setDurationMonths(plan.getDurationMonths());
        s.setFeatures(planService.grantedFeatures(plan.getCode(), student.getCategoryCode()));
        s.setCurrency(plan.getCurrency());
        s.setType(type);
        s.setStatus(Status.PENDING);
        return s;
    }

    private List<Subscription> unexpired(String userId) {
        return mongo.find(Query.query(Criteria.where("userId").is(userId).and("status").is(Status.ACTIVE)
                .and("endsAt").gt(Instant.now())), Subscription.class);
    }

    /** Ends a subscription and its entitlements. Returns false if its status did not allow that. */
    private boolean end(String id, List<Status> from, Status to, String reason) {
        boolean changed = transition(id, from, new Update().set("status", to).set("endedAt", Instant.now())
                .set("cancelReason", reason));
        if (changed) {
            entitlements.setActive(id, false);
        }
        return changed;
    }

    /** Atomic compare-and-set on the status. */
    private boolean transition(String id, List<Status> from, Update update) {
        return mongo.findAndModify(Query.query(Criteria.where("id").is(id).and("status").in(from)), update,
                FindAndModifyOptions.options().returnNew(true), Subscription.class) != null;
    }

    private Subscription require(String id) {
        Subscription s = mongo.findById(id, Subscription.class);
        if (s == null) {
            throw ApiException.notFound("SUBSCRIPTION_NOT_FOUND", "Subscription not found");
        }
        return s;
    }

    private Subscription requireOwn(String userId, String id) {
        Subscription s = require(id);
        if (!s.getUserId().equals(userId)) {
            throw ApiException.notFound("SUBSCRIPTION_NOT_FOUND", "Subscription not found");
        }
        return s;
    }

    private Instant plusMonths(Instant start, int months) {
        return start.atZone(zone()).plusMonths(months).toInstant();
    }

    private String date(Instant instant) {
        return DATE.format(instant.atZone(zone()));
    }

    private ZoneId zone() {
        return props.zone();
    }

    private static org.bson.types.Decimal128 toDecimal128(BigDecimal value) {
        return new org.bson.types.Decimal128(value);
    }

    private static Query byId(String id) {
        return Query.query(Criteria.where("id").is(id));
    }
}
