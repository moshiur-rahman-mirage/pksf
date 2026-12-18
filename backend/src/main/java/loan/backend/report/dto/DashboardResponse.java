package loan.backend.report.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/** Dashboard KPI cards (FR-RPT-01). Percentages are 0-100 with 2 decimals. */
public record DashboardResponse(
        long totalPos,
        long totalMembers,
        long activeLoans,
        BigDecimal disbursedThisMonth,
        long disbursedCountThisMonth,
        BigDecimal outstanding,
        BigDecimal collectionRate,
        BigDecimal par30,
        BigDecimal par90) implements Serializable {
}
