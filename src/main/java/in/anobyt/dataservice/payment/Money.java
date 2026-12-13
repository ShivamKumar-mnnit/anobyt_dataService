package in.anobyt.dataservice.payment;

import java.math.BigDecimal;

final class Money {

    private Money() {
    }

    /** Rupees to paise. Fails instead of rounding if there are fractions of a paisa. */
    static long toMinorUnits(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }
}
