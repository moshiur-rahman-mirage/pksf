package loan.backend.repayment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Splits a payment over installments (FR-RP-02). Pure arithmetic, no database:
 * oldest installment first, and inside each installment late fee, then interest, then principal.
 * An amount larger than what the first installments need moves on to the next ones (advance payment).
 */
public final class RepaymentAllocator {

    private RepaymentAllocator() {
    }

    /** What is still unpaid on one installment. */
    public record Due(int installmentNo, BigDecimal fee, BigDecimal interest, BigDecimal principal) {
    }

    /** How much of one installment this payment covers. */
    public record Part(int installmentNo, BigDecimal fee, BigDecimal interest, BigDecimal principal) {
        public BigDecimal total() {
            return fee.add(interest).add(principal);
        }
    }

    /** {@code leftover} is what no installment could take: more than the whole outstanding balance. */
    public record Result(List<Part> parts, BigDecimal leftover) {
    }

    /** @param dues oldest installment first */
    public static Result allocate(List<Due> dues, BigDecimal amount) {
        BigDecimal rest = amount;
        List<Part> parts = new ArrayList<>();

        for (Due due : dues) {
            if (rest.signum() == 0) {
                break;
            }
            BigDecimal fee = rest.min(due.fee());
            rest = rest.subtract(fee);
            BigDecimal interest = rest.min(due.interest());
            rest = rest.subtract(interest);
            BigDecimal principal = rest.min(due.principal());
            rest = rest.subtract(principal);

            Part part = new Part(due.installmentNo(), fee, interest, principal);
            if (part.total().signum() > 0) {
                parts.add(part);
            }
        }
        return new Result(parts, rest);
    }
}
