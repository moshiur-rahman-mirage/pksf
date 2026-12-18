package loan.backend.report;

import loan.backend.report.dto.MonthlyDisbursement;
import loan.backend.report.dto.PoOutstanding;
import loan.backend.report.dto.StatusCount;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Chart queries (FR-RPT-02). :poId is optional (null = all POs). */
@Repository
@RequiredArgsConstructor
public class ChartRepository {

    /** Last 12 months including this one; months without disbursements show 0. */
    private static final String TREND = """
            SELECT TO_CHAR(m.month, 'YYYY-MM')        AS month,
                   COALESCE(SUM(l.approved_amount), 0) AS amount,
                   COUNT(l.id)                         AS cnt
            FROM GENERATE_SERIES(DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '11 months',
                                 DATE_TRUNC('month', CURRENT_DATE), INTERVAL '1 month') AS m(month)
                     LEFT JOIN (SELECT l.id, l.approved_amount, l.disbursed_on
                                FROM loan l JOIN branch b ON b.id = l.branch_id
                                WHERE l.status IN ('DISBURSED', 'CLOSED')
                                  AND (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId)) l
                               ON l.disbursed_on >= m.month AND l.disbursed_on < m.month + INTERVAL '1 month'
            GROUP BY m.month
            ORDER BY m.month
            """;

    private static final String TOP_POS = """
            SELECT p.id, p.name, SUM(l.outstanding_amount) AS outstanding, COUNT(*) AS active_loans
            FROM loan l
                     JOIN branch b ON b.id = l.branch_id
                     JOIN po p ON p.id = b.po_id
            WHERE l.status = 'DISBURSED'
            GROUP BY p.id, p.name
            ORDER BY outstanding DESC, p.id
            LIMIT :limit
            """;

    private static final String STATUS = """
            SELECT l.status, COUNT(*) AS cnt, COALESCE(SUM(COALESCE(l.approved_amount, l.requested_amount)), 0) AS amount
            FROM loan l
                     JOIN branch b ON b.id = l.branch_id
            WHERE (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId)
            GROUP BY l.status
            ORDER BY cnt DESC, l.status
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public List<MonthlyDisbursement> disbursementTrend(Long poId) {
        return jdbc.query(TREND, new MapSqlParameterSource("poId", poId),
                (rs, i) -> new MonthlyDisbursement(rs.getString("month"), rs.getBigDecimal("amount"), rs.getLong("cnt")));
    }

    public List<PoOutstanding> topPosByOutstanding(int limit) {
        return jdbc.query(TOP_POS, new MapSqlParameterSource("limit", limit),
                (rs, i) -> new PoOutstanding(rs.getLong("id"), rs.getString("name"),
                        rs.getBigDecimal("outstanding"), rs.getLong("active_loans")));
    }

    public List<StatusCount> statusDistribution(Long poId) {
        return jdbc.query(STATUS, new MapSqlParameterSource("poId", poId),
                (rs, i) -> new StatusCount(rs.getString("status"), rs.getLong("cnt"), rs.getBigDecimal("amount")));
    }
}
