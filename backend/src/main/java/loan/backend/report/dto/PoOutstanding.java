package loan.backend.report.dto;

import java.io.Serializable;
import java.math.BigDecimal;

public record PoOutstanding(Long poId, String poName, BigDecimal outstanding, long activeLoans) implements Serializable {
}
