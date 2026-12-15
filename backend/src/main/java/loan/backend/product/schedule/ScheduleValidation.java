package loan.backend.product.schedule;

import loan.backend.product.InstallmentFrequency;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Input checks shared by all calculators. Throws IllegalArgumentException (see ScheduleCalculator). */
final class ScheduleValidation {

    private ScheduleValidation() {
    }

    static void check(BigDecimal principal, BigDecimal ratePa, int n,
                      InstallmentFrequency frequency, LocalDate startDate) {
        if (principal == null || principal.signum() <= 0) {
            throw new IllegalArgumentException("principal must be greater than 0");
        }
        if (ratePa == null || ratePa.signum() < 0) {
            throw new IllegalArgumentException("ratePa must not be negative");
        }
        if (n < 1) {
            throw new IllegalArgumentException("n must be at least 1");
        }
        if (frequency == null) {
            throw new IllegalArgumentException("frequency is required");
        }
        if (startDate == null) {
            throw new IllegalArgumentException("startDate is required");
        }
    }
}
