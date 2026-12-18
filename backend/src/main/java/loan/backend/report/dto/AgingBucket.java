package loan.backend.report.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/** One aging bucket: loans whose oldest unpaid installment is that many days past due. */
public record AgingBucket(String bucket, long loans, BigDecimal outstanding) implements Serializable {
}
