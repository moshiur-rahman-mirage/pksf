package loan.backend.loan;

import loan.backend.common.exception.BusinessConflictException;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static loan.backend.loan.LoanStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Every one of the 7 x 7 combinations is checked against the table below. */
class LoanStatusTest {

    private static final Map<LoanStatus, Set<LoanStatus>> VALID = Map.of(
            DRAFT, Set.of(SUBMITTED),
            SUBMITTED, Set.of(APPROVED, REJECTED, RETURNED),
            RETURNED, Set.of(SUBMITTED),
            APPROVED, Set.of(DISBURSED),
            REJECTED, Set.of(),
            DISBURSED, Set.of(CLOSED),
            CLOSED, Set.of());

    @Test
    void everyPairMatchesTheTable() {
        for (LoanStatus from : LoanStatus.values()) {
            for (LoanStatus to : LoanStatus.values()) {
                boolean expected = VALID.get(from).contains(to);
                assertThat(from.canMoveTo(to))
                        .as("%s -> %s", from, to)
                        .isEqualTo(expected);
            }
        }
    }

    @Test
    void validMoveDoesNotThrow() {
        DRAFT.requireMoveTo(SUBMITTED);
        SUBMITTED.requireMoveTo(APPROVED);
        APPROVED.requireMoveTo(DISBURSED);
    }

    @Test
    void illegalMoveThrowsConflict() {
        assertThatThrownBy(() -> DRAFT.requireMoveTo(APPROVED))
                .isInstanceOf(BusinessConflictException.class)
                .hasMessageContaining("DRAFT")
                .hasMessageContaining("APPROVED");
        assertThatThrownBy(() -> REJECTED.requireMoveTo(SUBMITTED))
                .isInstanceOf(BusinessConflictException.class);
        assertThatThrownBy(() -> APPROVED.requireMoveTo(APPROVED))
                .isInstanceOf(BusinessConflictException.class);
    }

    @Test
    void finalStatesHaveNoNextStatus() {
        assertThat(REJECTED.allowedNext()).isEmpty();
        assertThat(CLOSED.allowedNext()).isEmpty();
    }
}
