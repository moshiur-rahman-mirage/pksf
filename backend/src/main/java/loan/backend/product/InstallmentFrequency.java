package loan.backend.product;

import java.time.LocalDate;

public enum InstallmentFrequency {
    WEEKLY(52),
    MONTHLY(12);

    private final int periodsPerYear;

    InstallmentFrequency(int periodsPerYear) {
        this.periodsPerYear = periodsPerYear;
    }

    /** Installments in one year. Weekly uses 52, monthly uses 12. */
    public int periodsPerYear() {
        return periodsPerYear;
    }

    /**
     * Due date of installment {@code no} (1-based), counted from {@code start}.
     * Always counted from the start date, not from the previous due date, so a loan
     * starting on Jan 31 is due Feb 28, Mar 31, Apr 30 and not Feb 28, Mar 28, Apr 28.
     */
    public LocalDate dueDate(LocalDate start, int no) {
        return switch (this) {
            case WEEKLY -> start.plusWeeks(no);
            case MONTHLY -> start.plusMonths(no);
        };
    }
}
