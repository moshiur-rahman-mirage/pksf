package loan.backend.repayment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** What a collector asks first: how much is due now? */
public record DueResponse(
        Long loanId,
        String loanNo,
        /** Everything still owed on the loan. */
        BigDecimal outstanding,
        /** Unpaid part of installments that are already due (including late fees). */
        BigDecimal dueNow,
        /** The next installment that is not fully paid. */
        Integer nextInstallmentNo,
        LocalDate nextDueDate,
        BigDecimal nextInstallmentRemaining
) {}
