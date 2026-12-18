package loan.backend.report.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/** One point of the disbursement trend. month is "yyyy-MM". */
public record MonthlyDisbursement(String month, BigDecimal amount, long count) implements Serializable {
}
