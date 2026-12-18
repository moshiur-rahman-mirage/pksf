package loan.backend.repayment;

import loan.backend.loan.Loan;
import loan.backend.loan.LoanRepository;
import loan.backend.loan.LoanSchedule;
import loan.backend.loan.LoanScheduleRepository;
import loan.backend.loan.LoanStatus;
import loan.backend.report.ReportCacheEvictor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/** Marks installments that are past their due date plus grace days as OVERDUE and adds the late fee once (Step 6.8). */
@Service
@RequiredArgsConstructor
public class OverdueService {

    private final LoanRepository loanRepository;
    private final LoanScheduleRepository scheduleRepository;
    private final ReportCacheEvictor reportCache;

    /** Loans that have at least one unpaid installment due before today. */
    @Transactional(readOnly = true)
    public List<Long> loansToCheck(LocalDate today) {
        return scheduleRepository.findLoanIdsWithPendingDueBefore(today, LoanStatus.DISBURSED);
    }

    /** One loan per transaction, under the same row lock the payments use, so the two never overlap. */
    @Transactional
    public int markOverdue(Long loanId, LocalDate today) {
        Loan loan = loanRepository.findByIdForUpdate(loanId).orElse(null);
        if (loan == null || loan.getStatus() != LoanStatus.DISBURSED) {
            return 0;
        }

        int marked = 0;
        for (LoanSchedule s : scheduleRepository.findByLoanIdOrderByInstallmentNo(loanId)) {
            boolean late = today.isAfter(s.getDueDate().plusDays(loan.getGraceDays()));
            if (!"PENDING".equals(s.getStatus()) || !late || s.remaining().signum() <= 0) {
                continue;
            }
            s.setStatus("OVERDUE");
            marked++;

            if (s.getLateFeeDue().signum() == 0 && loan.getLateFeePct().signum() > 0) {
                BigDecimal fee = s.getTotalDue().multiply(loan.getLateFeePct())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                s.setLateFeeDue(fee);
                loan.setOutstandingAmount(loan.getOutstandingAmount().add(fee));
            }
        }
        if (marked > 0) {
            reportCache.evictAll();   // late fees raise the outstanding and move loans between aging buckets
        }
        return marked;
    }
}
