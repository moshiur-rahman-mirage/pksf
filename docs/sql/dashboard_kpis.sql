-- Report queries (Stage 7), PostgreSQL.
-- Everything the dashboard, chart and report endpoints run, written as plain SQL.
--
-- Parameters
--   :poId  optional PO filter. Pass NULL for "all POs". The queries use
--          (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId), so one query serves both cases.
--          For a quick test in a SQL console, replace :poId with NULL or a PO id.
--
-- Shared rules
--   * An "active" loan has status = 'DISBURSED'. CLOSED loans have outstanding 0, so they never count as active.
--   * loan.outstanding_amount = installments + late fees still owed (kept up to date by repayments).
--   * A loan is overdue by the age of its OLDEST unpaid installment (loan_schedule.status <> 'PAID'
--     and due_date < today). Each loan is counted once, in one bucket.
--   * loan has no po_id. A loan belongs to a PO through loan.branch_id -> branch.po_id.
--
-- Contents
--   Part A  Single KPI queries            (A1 outstanding, A2 PAR, A3 disbursed this month, A4 collection rate)
--   Part B  Dashboard in one query        (GET /dashboard)
--   Part C  Chart queries                 (GET /dashboard/charts/...)
--   Part D  Aging report                  (GET /reports/aging)


-- =====================================================================================================
-- PART A. Single KPI queries (Stage 7.1). Easiest to read; Part B combines them into one query.
-- =====================================================================================================

-- A1. Outstanding
-- What it does: total money still owed on all active loans.
-- Returns one row: outstanding.
SELECT COALESCE(SUM(l.outstanding_amount), 0) AS outstanding
FROM loan l
         JOIN branch b ON b.id = l.branch_id
WHERE l.status = 'DISBURSED'
  AND (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId);


-- A2. PAR30 (Portfolio at Risk)
-- What it does: the share of the outstanding that sits in loans more than 30 days overdue.
--   PAR30 % = outstanding of loans > 30 days late / total outstanding * 100.
--   A loan with no overdue installment is in the total but not in the "late" part.
--   Change 30 to 90 for PAR90.
-- Returns one row: par30_amount, outstanding, par30_pct (NULL when there is no outstanding).
WITH overdue AS (
    -- One row per overdue loan: the due date of its oldest unpaid installment.
    SELECT s.loan_id, MIN(s.due_date) AS oldest_unpaid_due
    FROM loan_schedule s
    WHERE s.status <> 'PAID'
      AND s.due_date < CURRENT_DATE
    GROUP BY s.loan_id
)
SELECT COALESCE(SUM(l.outstanding_amount) FILTER (WHERE CURRENT_DATE - o.oldest_unpaid_due > 30), 0) AS par30_amount,
       COALESCE(SUM(l.outstanding_amount), 0)                                                       AS outstanding,
       ROUND(100.0 * COALESCE(SUM(l.outstanding_amount) FILTER (WHERE CURRENT_DATE - o.oldest_unpaid_due > 30), 0)
                 / NULLIF(SUM(l.outstanding_amount), 0), 2)                                         AS par30_pct
FROM loan l
         JOIN branch b ON b.id = l.branch_id
         LEFT JOIN overdue o ON o.loan_id = l.id
WHERE l.status = 'DISBURSED'
  AND (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId);


-- A3. Disbursed this month
-- What it does: amount and number of loans disbursed from the 1st of this month to today.
--   Includes CLOSED loans, because a loan disbursed this month and already repaid was still disbursed this month.
--   The date range (>= first day, < first day of next month) lets Postgres use an index on disbursed_on.
-- Returns one row: disbursed_amount, disbursed_count.
SELECT COALESCE(SUM(l.approved_amount), 0) AS disbursed_amount,
       COUNT(*)                            AS disbursed_count
FROM loan l
         JOIN branch b ON b.id = l.branch_id
WHERE l.status IN ('DISBURSED', 'CLOSED')
  AND l.disbursed_on >= DATE_TRUNC('month', CURRENT_DATE)
  AND l.disbursed_on < DATE_TRUNC('month', CURRENT_DATE) + INTERVAL '1 month'
  AND (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId);


-- A4. Collection rate
-- What it does: of the principal and interest that has already fallen due, how much was actually paid.
--   Collection rate % = (paid principal + paid interest) / (principal due + interest due) * 100,
--   over installments with due_date <= today. Installments not yet due are left out, so paying
--   in advance does not inflate the rate. Late fees are left out, because they are not part of the schedule's due amount.
-- Returns one row: collected, due, collection_rate_pct (NULL when nothing has fallen due yet).
SELECT COALESCE(SUM(s.paid_principal + s.paid_interest), 0)                        AS collected,
       COALESCE(SUM(s.principal_due + s.interest_due), 0)                          AS due,
       ROUND(100.0 * SUM(s.paid_principal + s.paid_interest)
                 / NULLIF(SUM(s.principal_due + s.interest_due), 0), 2)            AS collection_rate_pct
FROM loan_schedule s
         JOIN loan l ON l.id = s.loan_id
         JOIN branch b ON b.id = l.branch_id
WHERE l.status IN ('DISBURSED', 'CLOSED')
  AND s.due_date <= CURRENT_DATE
  AND (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId);


-- =====================================================================================================
-- PART B. Dashboard in one query (GET /dashboard)
-- =====================================================================================================
-- What it does: all dashboard cards in one database round trip. The CTEs are the building blocks:
--   scoped_loan  loans of the chosen PO (or all POs). Every other part reads from this.
--   overdue      oldest unpaid due date per overdue loan (same as in A2).
--   active       DISBURSED loans with their days late (NULL days_late = not overdue).
--   collection   paid vs. due over installments already due (same as A4).
-- Then one SELECT of scalar sub-queries returns one column per card:
--   total_pos / total_members     counts of ACTIVE POs and ACTIVE members
--   active_loans                  number of DISBURSED loans
--   disbursed_amount / _count     as A3
--   outstanding                   as A1
--   collection_rate               as A4
--   par30 / par90                 as A2, with 30 and 90 days. 0 is returned instead of NULL by the Java code.
-- Returns one row.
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
        WHERE status = 'ACTIVE' AND (CAST(:poId AS BIGINT) IS NULL OR id = :poId))                    AS total_pos,
       (SELECT COUNT(*) FROM member m JOIN branch b ON b.id = m.branch_id
        WHERE m.status = 'ACTIVE' AND (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId))             AS total_members,
       (SELECT COUNT(*) FROM active)                                                                  AS active_loans,
       (SELECT COALESCE(SUM(approved_amount), 0) FROM scoped_loan
        WHERE status IN ('DISBURSED', 'CLOSED')
          AND disbursed_on >= DATE_TRUNC('month', CURRENT_DATE)
          AND disbursed_on < DATE_TRUNC('month', CURRENT_DATE) + INTERVAL '1 month')                  AS disbursed_amount,
       (SELECT COUNT(*) FROM scoped_loan
        WHERE status IN ('DISBURSED', 'CLOSED')
          AND disbursed_on >= DATE_TRUNC('month', CURRENT_DATE)
          AND disbursed_on < DATE_TRUNC('month', CURRENT_DATE) + INTERVAL '1 month')                  AS disbursed_count,
       (SELECT COALESCE(SUM(outstanding_amount), 0) FROM active)                                      AS outstanding,
       (SELECT ROUND(100.0 * collected / NULLIF(due, 0), 2) FROM collection)                          AS collection_rate,
       (SELECT ROUND(100.0 * SUM(outstanding_amount) FILTER (WHERE days_late > 30)
                     / NULLIF(SUM(outstanding_amount), 0), 2) FROM active)                            AS par30,
       (SELECT ROUND(100.0 * SUM(outstanding_amount) FILTER (WHERE days_late > 90)
                     / NULLIF(SUM(outstanding_amount), 0), 2) FROM active)                            AS par90;


-- =====================================================================================================
-- PART C. Chart queries (Stage 7.3, FR-RPT-02)
-- =====================================================================================================

-- C1. Disbursement trend (GET /dashboard/charts/disbursement-trend)
-- What it does: disbursed amount and loan count for each of the last 12 months, this month included.
--   GENERATE_SERIES builds the 12 months first and the loans are LEFT JOINed onto them,
--   so a month with no disbursement still appears, with 0, instead of leaving a gap in the chart.
-- Returns 12 rows, oldest first: month ('YYYY-MM'), amount, cnt.
SELECT TO_CHAR(m.month, 'YYYY-MM')         AS month,
       COALESCE(SUM(l.approved_amount), 0) AS amount,
       COUNT(l.id)                         AS cnt
FROM GENERATE_SERIES(DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '11 months',
                     DATE_TRUNC('month', CURRENT_DATE), INTERVAL '1 month') AS m(month)
         LEFT JOIN (SELECT l.id, l.approved_amount, l.disbursed_on
                    FROM loan l
                             JOIN branch b ON b.id = l.branch_id
                    WHERE l.status IN ('DISBURSED', 'CLOSED')
                      AND (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId)) l
                   ON l.disbursed_on >= m.month AND l.disbursed_on < m.month + INTERVAL '1 month'
GROUP BY m.month
ORDER BY m.month;


-- C2. Top POs by outstanding (GET /dashboard/charts/top-pos)
-- What it does: the 10 POs that are owed the most on their active loans, with how many active loans make it up.
--   Always across all POs (no :poId filter), because a "top 10 POs" for a single PO makes no sense.
--   The second ORDER BY column (p.id) makes the order stable when two POs have the same outstanding.
-- Parameter: :limit (10 in the code).
-- Returns up to 10 rows: id, name, outstanding, active_loans.
SELECT p.id, p.name, SUM(l.outstanding_amount) AS outstanding, COUNT(*) AS active_loans
FROM loan l
         JOIN branch b ON b.id = l.branch_id
         JOIN po p ON p.id = b.po_id
WHERE l.status = 'DISBURSED'
GROUP BY p.id, p.name
ORDER BY outstanding DESC, p.id
LIMIT :limit;


-- C3. Loan status distribution (GET /dashboard/charts/status-distribution)
-- What it does: how many loans are in each status (DRAFT ... CLOSED) and their total amount.
--   The amount is the approved amount, or the requested amount while the loan is not yet approved.
--   Statuses with no loans do not appear; the frontend fills in zeros if it needs a fixed legend.
-- Returns one row per status present: status, cnt, amount.
SELECT l.status,
       COUNT(*)                                                    AS cnt,
       COALESCE(SUM(COALESCE(l.approved_amount, l.requested_amount)), 0) AS amount
FROM loan l
         JOIN branch b ON b.id = l.branch_id
WHERE (CAST(:poId AS BIGINT) IS NULL OR b.po_id = :poId)
GROUP BY l.status
ORDER BY cnt DESC, l.status;


-- =====================================================================================================
-- PART D. Aging report (Stage 7.4, FR-RPT-04) (GET /reports/aging)
-- =====================================================================================================
-- What it does: splits the overdue loans into four age groups and shows, for each group, how many loans
--   there are and how much is outstanding on them. The age is days since the oldest unpaid installment fell due.
--     1-30   overdue 1 to 30 days
--     31-60  overdue 31 to 60 days
--     61-90  overdue 61 to 90 days
--     90+    overdue more than 90 days
--   The groups are made with CASE WHEN. The VALUES list at the end holds all four groups in order and the
--   loans are LEFT JOINed to it, so an empty group still shows up with 0 and the order never changes.
--   Loans that are not overdue are not in the report.
--   The 61-90 plus 90+ outstanding together equal the PAR60 amount; 90+ alone equals the PAR90 amount (check A2/B).
-- Returns 4 rows in fixed order: bucket, loans, outstanding.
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
ORDER BY v.ord;
