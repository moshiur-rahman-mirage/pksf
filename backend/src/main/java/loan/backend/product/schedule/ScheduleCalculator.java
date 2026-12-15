package loan.backend.product.schedule;

import loan.backend.product.InstallmentFrequency;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Builds a repayment schedule. One implementation per interest method (Strategy pattern):
 * {@code FlatCalculator} and {@code DecliningCalculator}.
 *
 * <p>Contract for every implementation:
 * <ul>
 *   <li>{@code principal} is the loan amount and must be greater than 0.</li>
 *   <li>{@code ratePa} is the annual interest rate in percent: 12 means 12% per year. It must not be negative.</li>
 *   <li>{@code n} is the number of installments and must be at least 1.</li>
 *   <li>The first installment is due one period after {@code startDate}
 *       (see {@link InstallmentFrequency#dueDate}).</li>
 *   <li>Returns exactly {@code n} installments, numbered 1..n, with money at scale 2 (HALF_UP).</li>
 *   <li>The sum of all {@code principal} values equals the loan principal exactly, and the last
 *       installment has {@code outstanding = 0.00}.</li>
 *   <li>Throws {@link IllegalArgumentException} for invalid input.</li>
 * </ul>
 */
public interface ScheduleCalculator {

    List<Installment> schedule(BigDecimal principal, BigDecimal ratePa, int n,
                               InstallmentFrequency frequency, LocalDate startDate);
}
