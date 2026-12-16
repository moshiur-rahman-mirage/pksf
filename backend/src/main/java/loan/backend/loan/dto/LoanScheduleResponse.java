package loan.backend.loan.dto;

import loan.backend.loan.LoanSchedule;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanScheduleResponse(
        int no,
        LocalDate dueDate,
        BigDecimal principal,
        BigDecimal interest,
        BigDecimal total,
        BigDecimal outstanding,
        BigDecimal paidAmount,
        String status
) {
    public static LoanScheduleResponse from(LoanSchedule s) {
        return new LoanScheduleResponse(s.getInstallmentNo(), s.getDueDate(), s.getPrincipalDue(),
                s.getInterestDue(), s.getTotalDue(), s.getOutstanding(), s.getPaidAmount(), s.getStatus());
    }
}
