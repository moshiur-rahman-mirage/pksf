package loan.backend.product.schedule;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One row of a repayment schedule (FR-RP-01).
 * All money values have scale 2. {@code total = principal + interest}.
 *
 * @param no          installment number, starting at 1
 * @param dueDate     date the installment is due
 * @param principal   principal part of this installment
 * @param interest    interest part of this installment
 * @param total       principal + interest
 * @param outstanding principal still owed after this installment is paid (0.00 on the last one)
 */
public record Installment(
        int no,
        LocalDate dueDate,
        BigDecimal principal,
        BigDecimal interest,
        BigDecimal total,
        BigDecimal outstanding
) {}
