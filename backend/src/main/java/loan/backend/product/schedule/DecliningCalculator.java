package loan.backend.product.schedule;

import loan.backend.product.InstallmentFrequency;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Declining-balance interest: interest each period is charged on the principal still owed.
 *
 * <pre>
 * i   = ratePa / 100 / periodsPerYear                 (periodic rate)
 * EMI = P x i x (1+i)^n / ((1+i)^n - 1)               (equal installment)
 * interest  = outstanding x i
 * principal = EMI - interest
 * </pre>
 *
 * With a zero rate the formula would divide by zero, so the loan is simply split into n equal parts.
 *
 * <p>Rounding (rule 4.5): every amount is rounded HALF_UP to 2 decimals. The last installment
 * repays exactly the principal that is left, so the principal column sums to the loan amount.
 * Its total can therefore differ from the EMI by a few cents.
 */
public class DecliningCalculator implements ScheduleCalculator {

    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    /** Enough digits for (1+i)^n with n up to a few hundred. */
    private static final MathContext PRECISE = MathContext.DECIMAL128;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Override
    public List<Installment> schedule(BigDecimal principal, BigDecimal ratePa, int n,
                                      InstallmentFrequency frequency, LocalDate startDate) {
        ScheduleValidation.check(principal, ratePa, n, frequency, startDate);

        BigDecimal loan = principal.setScale(SCALE, ROUNDING);
        BigDecimal periodicRate = ratePa.divide(
                HUNDRED.multiply(BigDecimal.valueOf(frequency.periodsPerYear())), PRECISE);
        BigDecimal emi = emi(loan, periodicRate, n);

        List<Installment> rows = new ArrayList<>(n);
        BigDecimal outstanding = loan;

        for (int no = 1; no <= n; no++) {
            boolean last = no == n;
            BigDecimal interestPart = outstanding.multiply(periodicRate).setScale(SCALE, ROUNDING);

            BigDecimal principalPart;
            if (last) {
                principalPart = outstanding;
            } else {
                // never below 0 and never more than what is left
                principalPart = emi.subtract(interestPart).max(BigDecimal.ZERO).min(outstanding);
            }

            outstanding = outstanding.subtract(principalPart);
            rows.add(new Installment(no, frequency.dueDate(startDate, no),
                    principalPart, interestPart, principalPart.add(interestPart), outstanding));
        }
        return rows;
    }

    /** Equal installment, rounded to 2 decimals. */
    private static BigDecimal emi(BigDecimal loan, BigDecimal i, int n) {
        if (i.signum() == 0) {
            return loan.divide(BigDecimal.valueOf(n), SCALE, ROUNDING);
        }
        BigDecimal growth = BigDecimal.ONE.add(i).pow(n, PRECISE);          // (1+i)^n
        BigDecimal emi = loan.multiply(i).multiply(growth)
                .divide(growth.subtract(BigDecimal.ONE), PRECISE);
        return emi.setScale(SCALE, ROUNDING);
    }
}
