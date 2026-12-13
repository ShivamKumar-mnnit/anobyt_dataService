package in.anobyt.dataservice.activity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StreakTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-03-10");

    @Test
    void countsConsecutiveDays() {
        assertThat(ActivityService.streak(List.of(), TODAY)).isEqualTo(new ActivityService.Streak(0, 0, false));
        assertThat(ActivityService.streak(List.of("2026-03-10", "2026-03-09", "2026-03-05", "2026-03-04", "2026-03-03"), TODAY))
                .isEqualTo(new ActivityService.Streak(2, 3, true));
        assertThat(ActivityService.streak(List.of("2026-03-09"), TODAY)).isEqualTo(new ActivityService.Streak(1, 1, false));
        assertThat(ActivityService.streak(List.of("2026-03-08"), TODAY)).isEqualTo(new ActivityService.Streak(0, 1, false));
    }
}
