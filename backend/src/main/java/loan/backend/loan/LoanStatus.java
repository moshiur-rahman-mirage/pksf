package loan.backend.loan;

import loan.backend.common.exception.BusinessConflictException;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/** Loan state machine (FR-LN-04). The only place that knows which moves are allowed. */
public enum LoanStatus {
    DRAFT,
    SUBMITTED,
    RETURNED,
    APPROVED,
    REJECTED,
    DISBURSED,
    CLOSED;

    private static final Map<LoanStatus, Set<LoanStatus>> ALLOWED = new EnumMap<>(LoanStatus.class);

    static {
        ALLOWED.put(DRAFT, Set.of(SUBMITTED));
        ALLOWED.put(SUBMITTED, Set.of(APPROVED, REJECTED, RETURNED));
        ALLOWED.put(RETURNED, Set.of(SUBMITTED));
        ALLOWED.put(APPROVED, Set.of(DISBURSED));
        ALLOWED.put(DISBURSED, Set.of(CLOSED));
        ALLOWED.put(REJECTED, Set.of());
        ALLOWED.put(CLOSED, Set.of());
    }

    public Set<LoanStatus> allowedNext() {
        return ALLOWED.get(this);
    }

    public boolean canMoveTo(LoanStatus next) {
        return ALLOWED.get(this).contains(next);
    }

    /** Throws 409 for an illegal move. */
    public void requireMoveTo(LoanStatus next) {
        if (!canMoveTo(next)) {
            throw new BusinessConflictException("A loan in status " + this + " cannot move to " + next);
        }
    }
}
