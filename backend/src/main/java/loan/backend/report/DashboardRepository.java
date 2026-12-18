package loan.backend.report;

import loan.backend.report.dto.DashboardResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

/** Dashboard KPIs as one native query (see docs/sql/dashboard_kpis.sql for the single-KPI versions). */
@Repository
@RequiredArgsConstructor
public class DashboardRepository {

    /**
     * :poId is optional (null = all POs).
     * "overdue" gives each loan the due date of its oldest unpaid installment; PAR counts the
     * outstanding of loans whose oldest unpaid installment is more than 30 / 90 days past due.
     * Collection rate = principal + interest paid / due, over installments already due.
     */
    private static final String SQL = """
            WITH scoped_loan AS (
                SELECT l.id, l.status, l.approved_amount, l.disbursed_on, l.outstanding_amount
                FROM loan l
                         JOIN branch b ON b.id = l.branch_id
                WHERE (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId)
            ),
            overdue AS (
                SELECT s.loan_id, MIN(s.due_date) AS oldest_unpaid_due
                FROM loan_schedule s
                WHERE s.status <> 'PAID' AND s.due_date < CURRENT_DATE
                GROUP BY s.loan_id
            ),
            active AS (
                SELECT sl.outstanding_amount, CURRENT_DATE - o.oldest_unpaid_due AS days_late
                FROM scoped_loan sl
                         LEFT JOIN overdue o ON o.loan_id = sl.id
                WHERE sl.status = 'DISBURSED'
            ),
            collection AS (
                SELECT COALESCE(SUM(s.paid_principal + s.paid_interest), 0) AS collected,
                       COALESCE(SUM(s.principal_due + s.interest_due), 0)   AS due
                FROM loan_schedule s
                         JOIN scoped_loan sl ON sl.id = s.loan_id
                WHERE sl.status IN ('DISBURSED', 'CLOSED') AND s.due_date <= CURRENT_DATE
            )
            SELECT (SELECT COUNT(*) FROM po
                    WHERE status = 'ACTIVE' AND (CAST(:poId AS BIGINT) IS NULL OR id = :poId))        AS total_pos,
                   (SELECT COUNT(*) FROM member m JOIN branch b ON b.id = m.branch_id
                    WHERE m.status = 'ACTIVE' AND (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId)) AS total_members,
                   (SELECT COUNT(*) FROM active)                                                      AS active_loans,
                   (SELECT COALESCE(SUM(approved_amount), 0) FROM scoped_loan
                    WHERE status IN ('DISBURSED', 'CLOSED')
                      AND disbursed_on >= DATE_TRUNC('month', CURRENT_DATE)
                      AND disbursed_on < DATE_TRUNC('month', CURRENT_DATE) + INTERVAL '1 month')      AS disbursed_amount,
                   (SELECT COUNT(*) FROM scoped_loan
                    WHERE status IN ('DISBURSED', 'CLOSED')
                      AND disbursed_on >= DATE_TRUNC('month', CURRENT_DATE)
                      AND disbursed_on < DATE_TRUNC('month', CURRENT_DATE) + INTERVAL '1 month')      AS disbursed_count,
                   (SELECT COALESCE(SUM(outstanding_amount), 0) FROM active)                          AS outstanding,
                   (SELECT ROUND(100.0 * collected / NULLIF(due, 0), 2) FROM collection)              AS collection_rate,
                   (SELECT ROUND(100.0 * SUM(outstanding_amount) FILTER (WHERE days_late > 30)
                                 / NULLIF(SUM(outstanding_amount), 0), 2) FROM active)                AS par30,
                   (SELECT ROUND(100.0 * SUM(outstanding_amount) FILTER (WHERE days_late > 90)
                                 / NULLIF(SUM(outstanding_amount), 0), 2) FROM active)                AS par90
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public DashboardResponse load(Long poId) {
        return jdbc.queryForObject(SQL, new MapSqlParameterSource("poId", poId), (rs, i) -> new DashboardResponse(
                rs.getLong("total_pos"),
                rs.getLong("total_members"),
                rs.getLong("active_loans"),
                rs.getBigDecimal("disbursed_amount"),
                rs.getLong("disbursed_count"),
                rs.getBigDecimal("outstanding"),
                orZero(rs.getBigDecimal("collection_rate")),
                orZero(rs.getBigDecimal("par30")),
                orZero(rs.getBigDecimal("par90"))));
    }

    private static BigDecimal orZero(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
