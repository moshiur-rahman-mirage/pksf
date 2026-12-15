package loan.backend.product.schedule;

import loan.backend.product.InstallmentFrequency;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Flat interest: interest is charged on the original principal for the whole term.
 *
 * <pre>
 * interest_total = P x rate x t        (t = n / periodsPerYear, in years)
 * installment    = (P + interest_total) / n
 * </pre>
 *
 * Example: 12,000 at 12% for 12 monthly installments gives interest_total = 1,440,
 * so each installment is 1,120 (principal 1,000 + interest 120).
 *
 * <p>Principal and interest are each split evenly and rounded HALF_UP to 2 decimals.
 * The last installment takes whatever is left, so both totals are exact (rounding rule 4.5).
 */
public class FlatCalculator implements ScheduleCalculator {

    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Override
    public List<Installment> schedule(BigDecimal principal, BigDecimal ratePa, int n,
                                      InstallmentFrequency frequency, LocalDate startDate) {
        ScheduleValidation.check(principal, ratePa, n, frequency, startDate);

        BigDecimal loan = principal.setScale(SCALE, ROUNDING);
        BigDecimal count = BigDecimal.valueOf(n);

        // P x (rate / 100) x (n / periodsPerYear), rounded once at the end
        BigDecimal totalInterest = loan.multiply(ratePa).multiply(count)
                .divide(HUNDRED.multiply(BigDecimal.valueOf(frequency.periodsPerYear())), SCALE, ROUNDING);

        BigDecimal basePrincipal = loan.divide(count, SCALE, ROUNDING);
        BigDecimal baseInterest = totalInterest.divide(count, SCALE, ROUNDING);

        List<Installment> rows = new ArrayList<>(n);
        BigDecimal outstanding = loan;
        BigDecimal interestLeft = totalInterest;

        for (int no = 1; no <= n; no++) {
            boolean last = no == n;
            // min() stops rounding from ever taking more than what is left
            BigDecimal principalPart = last ? outstanding : basePrincipal.min(outstanding);
            BigDecimal interestPart = last ? interestLeft : baseInterest.min(interestLeft);

            outstanding = outstanding.subtract(principalPart);
            interestLeft = interestLeft.subtract(interestPart);

            rows.add(new Installment(no, frequency.dueDate(startDate, no),
                    principalPart, interestPart, principalPart.add(interestPart), outstanding));
        }
        return rows;
    }
}
