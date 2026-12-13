package in.anobyt.dataservice.entitlement;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class UsagePeriodTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final Instant START = Instant.parse("2026-01-31T06:00:00Z");
    private static final Instant END = Instant.parse("2026-07-31T06:00:00Z");

    private static UsagePeriod.Window at(UsagePeriod period, String now) {
        return period.windowAt(Instant.parse(now), START, END, ZONE);
    }

    @Test
    void weeksCountFromTheStart() {
        assertThat(at(UsagePeriod.WEEKLY, "2026-02-07T05:59:59Z").key()).isEqualTo("W0");
        assertThat(at(UsagePeriod.WEEKLY, "2026-02-07T06:00:00Z")).isEqualTo(new UsagePeriod.Window("W1", Instant.parse("2026-02-14T06:00:00Z")));
    }

    @Test
    void shortMonthsNeverProduceAnEndedWindow() {
        assertThat(at(UsagePeriod.MONTHLY, "2026-02-28T05:00:00Z")).isEqualTo(new UsagePeriod.Window("M0", Instant.parse("2026-02-28T06:00:00Z")));
        assertThat(at(UsagePeriod.MONTHLY, "2026-02-28T07:00:00Z")).isEqualTo(new UsagePeriod.Window("M1", Instant.parse("2026-03-31T06:00:00Z")));
        assertThat(at(UsagePeriod.MONTHLY, "2026-03-31T07:00:00Z").key()).isEqualTo("M2");
    }

    @Test
    void windowsEndWithTheSubscription() {
        assertThat(at(UsagePeriod.SUBSCRIPTION, "2026-03-01T00:00:00Z").endsAt()).isEqualTo(END);
        assertThat(at(UsagePeriod.WEEKLY, "2026-07-30T00:00:00Z").endsAt()).isEqualTo(END);
    }
}
