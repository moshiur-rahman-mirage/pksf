package loan.backend.report;

import loan.backend.report.dto.AgingBucket;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Overdue (aging) report, FR-RPT-04. :poId is optional (null = all POs). */
@Repository
@RequiredArgsConstructor
public class AgingRepository {

    /**
     * A loan falls in one bucket, by the age of its oldest unpaid installment.
     * The VALUES list keeps all four buckets, in order, even when empty.
     */
    private static final String SQL = """
            WITH overdue AS (
                SELECT s.loan_id, CURRENT_DATE - MIN(s.due_date) AS days_late
                FROM loan_schedule s
                WHERE s.status <> 'PAID' AND s.due_date < CURRENT_DATE
                GROUP BY s.loan_id
            ),
            bucketed AS (
                SELECT CASE WHEN o.days_late <= 30 THEN '1-30'
                            WHEN o.days_late <= 60 THEN '31-60'
                            WHEN o.days_late <= 90 THEN '61-90'
                            ELSE '90+' END AS bucket,
                       l.outstanding_amount
                FROM overdue o
                         JOIN loan l ON l.id = o.loan_id
                         JOIN branch b ON b.id = l.branch_id
                WHERE l.status = 'DISBURSED'
                  AND (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId)
            )
            SELECT v.bucket, COUNT(bk.bucket) AS loans, COALESCE(SUM(bk.outstanding_amount), 0) AS outstanding
            FROM (VALUES (1, '1-30'), (2, '31-60'), (3, '61-90'), (4, '90+')) AS v(ord, bucket)
                     LEFT JOIN bucketed bk ON bk.bucket = v.bucket
            GROUP BY v.ord, v.bucket
            ORDER BY v.ord
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public List<AgingBucket> aging(Long poId) {
        return jdbc.query(SQL, new MapSqlParameterSource("poId", poId),
                (rs, i) -> new AgingBucket(rs.getString("bucket"), rs.getLong("loans"), rs.getBigDecimal("outstanding")));
    }
}
