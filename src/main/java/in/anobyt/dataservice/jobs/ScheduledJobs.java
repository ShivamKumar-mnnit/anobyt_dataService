package in.anobyt.dataservice.jobs;

import in.anobyt.dataservice.booking.BookingService;
import in.anobyt.dataservice.government.GovernmentImport;
import in.anobyt.dataservice.government.GovernmentImportService;
import in.anobyt.dataservice.interviews.Interview;
import in.anobyt.dataservice.payment.PaymentService;
import in.anobyt.dataservice.problems.JudgeService;
import in.anobyt.dataservice.subscription.SubscriptionService;
import in.anobyt.dataservice.support.SupportSession;
import in.anobyt.dataservice.tests.MockTestService;
import in.anobyt.dataservice.workshops.WorkshopService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Every job is safe to repeat. Access checks never depend on a job having run in time. */
@Component
@ConditionalOnProperty(name = "app.jobs.enabled", havingValue = "true")
@RequiredArgsConstructor
public class ScheduledJobs {

    private final SubscriptionService subscriptions;
    private final PaymentService payments;
    private final MockTestService tests;
    private final BookingService bookings;
    private final WorkshopService workshops;
    private final JudgeService judge;
    private final GovernmentImportService governmentImport;

    /** Every night at 12:00 AM Indian time. */
    @Scheduled(cron = "0 0 0 * * *", zone = "${app.zone}")
    public void importGovernmentJobs() {
        governmentImport.run(GovernmentImport.Trigger.SCHEDULE);
    }

    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT30S")
    public void expireSubscriptions() {
        subscriptions.expireEnded();
    }

    @Scheduled(fixedDelayString = "PT2M", initialDelayString = "PT40S")
    public void fulfilPaidOrders() {
        payments.retryUnfulfilled();
    }

    @Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT20S")
    public void submitExpiredTests() {
        tests.submitExpiredAttempts();
    }

    @Scheduled(fixedDelayString = "PT5S", initialDelayString = "PT15S")
    public void completeJudgedTests() {
        tests.completeJudgedResults();
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT1M")
    public void closeAbandonedCheckouts() {
        subscriptions.closeAbandonedCheckouts();
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT2M")
    public void remindExpiringSubscriptions() {
        subscriptions.sendExpiryReminders();
    }

    @Scheduled(fixedDelayString = "PT15M", initialDelayString = "PT1M")
    public void remindSessions() {
        bookings.sendReminders(Interview.class);
        bookings.sendReminders(SupportSession.class);
        workshops.sendReminders();
    }

    @Scheduled(fixedDelayString = "PT1S", initialDelayString = "PT5S")
    public void judgeSubmissions() {
        judge.judgeQueued();
    }

    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT10S")
    public void requeueInterruptedSubmissions() {
        judge.requeueInterrupted();
    }
}
