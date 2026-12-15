-- Demo loan products for development (one flat, one declining).
INSERT INTO loan_product (code, name, min_amount, max_amount, rate_pa, interest_method, frequency,
                          processing_fee_pct, late_fee_pct, grace_days, status, created_by)
VALUES ('FLAT-MONTHLY', 'Flat Monthly Loan', 5000.00, 100000.00, 12.00, 'FLAT', 'MONTHLY',
        1.00, 2.00, 3, 'ACTIVE', 'SYSTEM'),
       ('DECL-MONTHLY', 'Declining Monthly Loan', 5000.00, 200000.00, 12.00, 'DECLINING', 'MONTHLY',
        1.00, 2.00, 3, 'ACTIVE', 'SYSTEM'),
       ('FLAT-WEEKLY', 'Flat Weekly Loan', 3000.00, 50000.00, 10.00, 'FLAT', 'WEEKLY',
        0.50, 1.00, 1, 'ACTIVE', 'SYSTEM');

INSERT INTO loan_product_tenure (product_id, tenure)
SELECT p.id, t.tenure
FROM loan_product p
         JOIN (VALUES ('FLAT-MONTHLY', 6), ('FLAT-MONTHLY', 12), ('FLAT-MONTHLY', 24),
                      ('DECL-MONTHLY', 6), ('DECL-MONTHLY', 12), ('DECL-MONTHLY', 24), ('DECL-MONTHLY', 36),
                      ('FLAT-WEEKLY', 26), ('FLAT-WEEKLY', 52)) AS t (code, tenure)
              ON t.code = p.code;
