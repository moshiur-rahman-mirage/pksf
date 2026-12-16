package loan.backend.repayment.dto;

import loan.backend.repayment.PaymentMethod;
import loan.backend.repayment.Repayment;
import loan.backend.repayment.RepaymentAllocation;
import loan.backend.repayment.RepaymentType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record RepaymentResponse(
        Long id,
        Long loanId,
        String receiptNo,
        RepaymentType type,
        BigDecimal amount,
        LocalDate paidOn,
        PaymentMethod method,
        String reference,
        String receivedBy,
        boolean reversed,
        Long reversesId,
        String reason,
        List<Part> allocations,
        LocalDateTime createdAt
) {
    public record Part(int installmentNo, BigDecimal fee, BigDecimal interest, BigDecimal principal) {
    }

    public static RepaymentResponse from(Repayment r, List<RepaymentAllocation> allocations) {
        return new RepaymentResponse(r.getId(), r.getLoan().getId(), r.getReceiptNo(), r.getType(),
                r.getAmount(), r.getPaidOn(), r.getMethod(), r.getReference(), r.getReceivedBy(),
                r.isReversed(), r.getReversesId(), r.getReason(),
                allocations.stream()
                        .map(a -> new Part(a.getInstallmentNo(), a.getFeePart(), a.getInterestPart(), a.getPrincipalPart()))
                        .toList(),
                r.getCreatedAt());
    }
}
