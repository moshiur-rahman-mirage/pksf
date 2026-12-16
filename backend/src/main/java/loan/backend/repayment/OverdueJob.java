package loan.backend.repayment;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class OverdueJob {

    private static final Logger log = LoggerFactory.getLogger(OverdueJob.class);

    private final OverdueService overdueService;

    /** Every night at 01:00 server time. */
    @Scheduled(cron = "${app.loan.overdue-cron:0 0 1 * * *}")
    public void run() {
        LocalDate today = LocalDate.now();
        int total = 0;
        for (Long loanId : overdueService.loansToCheck(today)) {
            try {
                total += overdueService.markOverdue(loanId, today);
            } catch (RuntimeException e) {
                log.warn("Overdue check failed for loan {}", loanId, e);   // one bad loan must not stop the rest
            }
        }
        log.info("Overdue job finished: {} installments marked OVERDUE", total);
    }
}
