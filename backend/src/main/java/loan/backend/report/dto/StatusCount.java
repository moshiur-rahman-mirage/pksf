package loan.backend.report.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/** Loans per status; amount is the approved amount (requested amount while not yet approved). */
public record StatusCount(String status, long count, BigDecimal amount) implements Serializable {
}
