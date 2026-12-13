package in.anobyt.dataservice.entitlement;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

/** How often a usage limit resets. Periods are counted from the start of the subscription, not the calendar. */
public enum UsagePeriod {
    WEEKLY, MONTHLY, SUBSCRIPTION;

    public record Window(String key, Instant endsAt) {
    }

    public Window windowAt(Instant now, Instant subscriptionStart, Instant subscriptionEnd, ZoneId zone) {
        return switch (this) {
            case SUBSCRIPTION -> new Window("ALL", subscriptionEnd);
            case WEEKLY -> {
                long week = Duration.between(subscriptionStart, now).toDays() / 7;
                yield new Window("W" + week, earlier(subscriptionStart.plus((week + 1) * 7, ChronoUnit.DAYS), subscriptionEnd));
            }
            case MONTHLY -> {
                ZonedDateTime start = subscriptionStart.atZone(zone);
                long month = ChronoUnit.MONTHS.between(start, now.atZone(zone));
                // Month lengths differ (31 Jan + 1 month = 28 Feb), so the computed window may already be over.
                if (!now.isBefore(start.plusMonths(month + 1).toInstant())) {
                    month++;
                }
                yield new Window("M" + month, earlier(start.plusMonths(month + 1).toInstant(), subscriptionEnd));
            }
        };
    }

    private static Instant earlier(Instant a, Instant b) {
        return a.isBefore(b) ? a : b;
    }
}
