-- Demo data for the dashboard (development only; remove this migration in production).
--
-- Adds on top of V11/V13:
--   * 5 more partner organizations (NGO / MFI / COOPERATIVE, one INACTIVE) with branches
--   * 1 field officer per new active branch (user + officer profile), plus one PO manager per PO
--   * ~600 members (mixed gender, status, income) spread over all active branches
--   * ~700 loans in every status, disbursed over the last ~18 months, with real schedules
--     (same FLAT / DECLINING maths as the Java calculators), repayments, allocations,
--     late fees and status history.
--
-- Payers are generated as good (on time), average (some late) and delinquent (stop paying),
-- and the share of delinquent payers differs per PO and branch, so PAR, aging and
-- top-PO charts all show different values.
--
-- All new users share the password: Password@123 (same hash as V11).
-- Dates are relative to CURRENT_DATE, so the data always looks recent when the migration runs.
-- setseed() makes the random numbers repeatable.

DO
$$
DECLARE
    pw_hash TEXT;

    female_first TEXT[] := ARRAY['Rina','Salma','Fatema','Rokeya','Nasrin','Shirin','Morjina','Jahanara','Taslima',
        'Rahima','Sultana','Parvin','Halima','Rojina','Amena','Laily','Shapla','Nazma','Khadija','Beauty'];
    male_first TEXT[] := ARRAY['Karim','Rahim','Jamal','Abdul','Kamal','Hasan','Mizanur','Alamgir','Shahin','Babul',
        'Faruk','Sohel','Rubel','Jahid','Monir','Nurul'];
    last_names TEXT[] := ARRAY['Begum','Khatun','Akter','Hossain','Islam','Mia','Uddin','Rahman','Sarker','Ali',
        'Chowdhury','Biswas','Sheikh','Molla'];
    occupations TEXT[] := ARRAY['Farmer','Small trader','Tailor','Day laborer','Fisherman','Home-based worker',
        'Rickshaw puller','Dairy farmer','Potter','Tea stall owner'];
    purposes TEXT[] := ARRAY['Cattle rearing','Small grocery shop','Tailoring business','Poultry farming','Rice trading',
        'Handicrafts','Vegetable cultivation','Rickshaw purchase','Fish farming','Tea stall expansion'];
    relations TEXT[] := ARRAY['Husband','Father','Brother','Son','Neighbour','Mother'];
    reject_reasons TEXT[] := ARRAY['Insufficient repayment capacity','Existing debt too high','Incomplete documents'];
    return_reasons TEXT[] := ARRAY['Guarantor details unclear','Please attach income proof','Purpose needs more detail'];
    officer_names TEXT[] := ARRAY['Nasir Uddin','Farhana Yasmin','Tanvir Ahmed','Mitu Rani','Sabbir Hossain',
        'Lipi Akter','Arif Chowdhury','Shumi Khatun','Rafiq Mia','Joya Sarker','Imran Sheikh','Dilruba Begum'];

    -- loop variables
    br RECORD;
    m RECORD;
    prod RECORD;
    uid BIGINT;
    idx INT := 0;

    pass INT;
    borrow_p DOUBLE PRECISION;
    next_start DATE;
    span INT;
    applied DATE;
    avail INT;
    r DOUBLE PRECISION;
    st TEXT;
    final_st TEXT;
    pcode TEXT;
    decider TEXT;
    maker TEXT;
    disb DATE;
    dec_date DATE;
    req_amt NUMERIC;
    app_amt NUMERIC;
    eff NUMERIC;
    n INT;
    ppy INT;
    loan_id BIGINT;
    loan_no TEXT;
    sub_ts TIMESTAMP;
    dec_ts TIMESTAMP;
    reason TEXT;

    -- schedule state
    i_rate NUMERIC;
    emi NUMERIC;
    base_p NUMERIC;
    base_i NUMERIC;
    int_left NUMERIC;
    bal_prev NUMERIC;
    bal NUMERIC;
    p_k NUMERIC;
    i_k NUMERIC;
    tot NUMERIC;
    due DATE;
    fee NUMERIC;
    paid_p NUMERIC;
    paid_i NUMERIC;
    paid_f NUMERIC;
    lf_due NUMERIC;
    paid_on DATE;
    sched_st TEXT;
    pay_mode TEXT;
    part_amt NUMERIC;
    bh TEXT;
    d_p DOUBLE PRECISION;
    stop_no INT;
    all_paid BOOLEAN;
    last_paid DATE;
    sum_i NUMERIC;
    sum_tot NUMERIC;
    out_amt NUMERIC;
    pay_method TEXT;
    rep_id BIGINT;
    k INT;
BEGIN
    PERFORM setseed(0.42);
    -- reuse the demo password hash of V11 (a literal with dollar signs inside a DO block confuses the migration parser)
    SELECT password_hash INTO pw_hash FROM users WHERE username = 'pksf_admin';

    ------------------------------------------------------------------ 1. POs
    INSERT INTO po (code, name, email, registration_no, type, district, division, upazila, address, phone,
                    contact_name, status, joined_on, credit_limit, created_by)
    VALUES ('PO-UDDOG',    'Uddog Rural Foundation',     'info@uddog.example.org',    'REG-2019-0101', 'NGO',
            'Rajshahi',   'Rajshahi',   'Boalia',  'Rajshahi Sadar',   '+8801710200001', 'Mahbub Alam',    'ACTIVE',
            DATE '2023-03-01', 20000000.00, 'SYSTEM'),
           ('PO-PROGATI',  'Progati Microfinance',       'info@progati.example.org',  'REG-2018-0042', 'MFI',
            'Chattogram', 'Chattogram', 'Pahartali', 'Pahartali, Chattogram', '+8801710200002', 'Selina Parvin',  'ACTIVE',
            DATE '2022-07-01', 35000000.00, 'SYSTEM'),
           ('PO-SOHOZ',    'Sohoz Cooperative Society',  'info@sohoz.example.org',    'REG-2020-0310', 'COOPERATIVE',
            'Khulna',     'Khulna',     'Sonadanga', 'Khulna Sadar',   '+8801710200003', 'Anwar Hossain',  'ACTIVE',
            DATE '2023-09-01', 12000000.00, 'SYSTEM'),
           ('PO-NARI',     'Nari Unnayan Sangstha',      'info@nari.example.org',     'REG-2021-0777', 'NGO',
            'Sylhet',     'Sylhet',     'Kotwali', 'Sylhet Sadar',     '+8801710200004', 'Rehana Chowdhury', 'ACTIVE',
            DATE '2024-02-01', 8000000.00,  'SYSTEM'),
           ('PO-OLD',      'Barishal Old Foundation',    'info@old-po.example.org',   'REG-2015-0009', 'MFI',
            'Barishal',   'Barishal',   'Barishal Sadar', 'Barishal',  '+8801710200005', 'Habibur Rahman', 'INACTIVE',
            DATE '2020-01-01', 3000000.00,  'SYSTEM');

    ------------------------------------------------------------------ 2. Branches
    INSERT INTO branch (po_id, code, name, address, opened_on, status, created_by)
    SELECT po.id, v.code, v.name, v.address, v.opened_on, v.status, 'SYSTEM'
    FROM (VALUES ('PO-UDDOG',   'BR-RAJ-01', 'Rajshahi Sadar Branch', 'Boalia, Rajshahi',        DATE '2023-04-01', 'ACTIVE'),
                 ('PO-UDDOG',   'BR-RAJ-02', 'Natore Branch',         'Natore Sadar',            DATE '2023-08-01', 'ACTIVE'),
                 ('PO-UDDOG',   'BR-RAJ-03', 'Bogura Branch',         'Bogura Sadar',            DATE '2024-01-15', 'ACTIVE'),
                 ('PO-PROGATI', 'BR-CTG-01', 'Pahartali Branch',      'Pahartali, Chattogram',   DATE '2022-08-01', 'ACTIVE'),
                 ('PO-PROGATI', 'BR-CTG-02', 'Cox''s Bazar Branch',   'Cox''s Bazar Sadar',      DATE '2023-01-10', 'ACTIVE'),
                 ('PO-PROGATI', 'BR-CTG-03', 'Cumilla Branch',        'Cumilla Sadar',           DATE '2023-06-01', 'ACTIVE'),
                 ('PO-PROGATI', 'BR-CTG-04', 'Feni Branch (closed)',  'Feni Sadar',              DATE '2022-09-01', 'INACTIVE'),
                 ('PO-SOHOZ',   'BR-KHL-01', 'Khulna Sadar Branch',   'Sonadanga, Khulna',       DATE '2023-10-01', 'ACTIVE'),
                 ('PO-SOHOZ',   'BR-KHL-02', 'Jashore Branch',        'Jashore Sadar',           DATE '2024-01-01', 'ACTIVE'),
                 ('PO-SOHOZ',   'BR-KHL-03', 'Satkhira Branch',       'Satkhira Sadar',          DATE '2024-03-01', 'ACTIVE'),
                 ('PO-NARI',    'BR-SYL-01', 'Sylhet Sadar Branch',   'Kotwali, Sylhet',         DATE '2024-03-01', 'ACTIVE'),
                 ('PO-NARI',    'BR-SYL-02', 'Moulvibazar Branch',    'Moulvibazar Sadar',       DATE '2024-05-01', 'ACTIVE'),
                 ('PO-OLD',     'BR-BAR-01', 'Barishal Branch',       'Barishal Sadar',          DATE '2020-02-01', 'INACTIVE')
         ) AS v (po_code, code, name, address, opened_on, status)
             JOIN po ON po.code = v.po_code;

    ------------------------------------------------------------------ 3. PO managers and field officers
    INSERT INTO users (username, email, password_hash, role, enabled, created_by)
    VALUES ('po_manager_uddog',   'po_manager_uddog@abc.com',   pw_hash, 'PO_MANAGER', TRUE, 'SYSTEM'),
           ('po_manager_progati', 'po_manager_progati@abc.com', pw_hash, 'PO_MANAGER', TRUE, 'SYSTEM'),
           ('po_manager_sohoz',   'po_manager_sohoz@abc.com',   pw_hash, 'PO_MANAGER', TRUE, 'SYSTEM'),
           ('po_manager_nari',    'po_manager_nari@abc.com',    pw_hash, 'PO_MANAGER', TRUE, 'SYSTEM');

    FOR br IN
        SELECT b.id, b.code, b.opened_on
        FROM branch b
                 JOIN po ON po.id = b.po_id
        WHERE b.status = 'ACTIVE' AND po.code <> 'PO-DEMO'
        ORDER BY b.id
        LOOP
            idx := idx + 1;
            INSERT INTO users (username, email, password_hash, role, enabled, created_by)
            VALUES ('officer_' || lower(replace(substr(br.code, 4), '-', '_')),
                    'officer_' || lower(replace(substr(br.code, 4), '-', '_')) || '@abc.com',
                    pw_hash, 'FIELD_OFFICER', TRUE, 'SYSTEM')
            RETURNING id INTO uid;

            INSERT INTO field_officer (user_id, branch_id, employee_code, full_name, phone, joined_on, status, created_by)
            VALUES (uid, br.id, 'EMP-' || lpad((100 + idx)::text, 3, '0'),
                    officer_names[1 + (idx - 1) % array_length(officer_names, 1)],
                    '+88017120' || lpad((10000 + idx)::text, 6, '0'),
                    br.opened_on + 14, 'ACTIVE', 'SYSTEM');
        END LOOP;

    -- branch -> username of its first ACTIVE officer (used as the loan maker / collector)
    CREATE TEMP TABLE seed_branch_officer ON COMMIT DROP AS
    SELECT DISTINCT ON (fo.branch_id) fo.branch_id, u.username
    FROM field_officer fo
             JOIN users u ON u.id = fo.user_id
    WHERE fo.status = 'ACTIVE'
    ORDER BY fo.branch_id, fo.id;

    ------------------------------------------------------------------ 4. Members (45 per active branch)
    INSERT INTO member (member_no, branch_id, name_en, father_name, dob, gender, nid, phone, address, occupation,
                        monthly_income, status, created_at, updated_at, created_by)
    SELECT 'MEM-' || lpad(nextval('member_no_seq')::text, 8, '0'),
           x.branch_id,
           CASE WHEN x.gender = 'MALE'
                    THEN male_first[1 + floor(x.r1 * array_length(male_first, 1))::int]
                    ELSE female_first[1 + floor(x.r1 * array_length(female_first, 1))::int] END
               || ' ' || last_names[1 + floor(x.r2 * array_length(last_names, 1))::int],
           male_first[1 + floor(x.r3 * array_length(male_first, 1))::int]
               || ' ' || last_names[1 + floor(x.r2 * array_length(last_names, 1))::int],
           CURRENT_DATE - (20 * 365 + floor(x.r4 * 40 * 365))::int,
           x.gender,
           (1990000000000 + x.branch_id * 10000 + x.g)::text,
           '01' || (3 + floor(x.r5 * 7))::int || lpad(floor(x.r6 * 100000000)::bigint::text, 8, '0'),
           'Village ' || (x.g % 12 + 1) || ', ' || x.branch_name,
           occupations[1 + floor(x.r7 * array_length(occupations, 1))::int],
           6000 + floor(x.r8 * 30)::int * 1000,
           CASE WHEN x.rs < 0.88 THEN 'ACTIVE'
                WHEN x.rs < 0.94 THEN 'INACTIVE'
                WHEN x.rs < 0.97 THEN 'EXITED'
                ELSE 'BLACKLISTED' END,
           x.created_ts, x.created_ts, 'SYSTEM'
    FROM (SELECT b.id AS branch_id, b.name AS branch_name, g,
                 CASE WHEN random() < 0.70 THEN 'FEMALE' WHEN random() < 0.93 THEN 'MALE' ELSE 'OTHER' END AS gender,
                 random() AS r1, random() AS r2, random() AS r3, random() AS r4,
                 random() AS r5, random() AS r6, random() AS r7, random() AS r8, random() AS rs,
                 (now() - (720 * power(random(), 1.0) || ' days')::interval)::timestamp AS created_ts
          FROM branch b
                   JOIN po ON po.id = b.po_id
                   CROSS JOIN generate_series(1, 45) AS g
          WHERE b.status = 'ACTIVE' AND po.status = 'ACTIVE') x;

    ------------------------------------------------------------------ 5. Loans, schedules, repayments
    FOR m IN
        SELECT mem.id AS member_id, mem.branch_id, mem.status, mem.created_at::date AS cdate,
               b.code AS bcode, po.code AS pcode, po.id AS poid, so.username AS officer
        FROM member mem
                 JOIN branch b ON b.id = mem.branch_id
                 JOIN po ON po.id = b.po_id
                 LEFT JOIN seed_branch_officer so ON so.branch_id = mem.branch_id
        ORDER BY mem.id
        LOOP
            next_start := m.cdate;
            borrow_p := CASE m.status WHEN 'ACTIVE' THEN 0.80 WHEN 'EXITED' THEN 0.50 ELSE 0.30 END;
            maker := coalesce(m.officer, 'officer_rina');
            decider := CASE WHEN m.pcode = 'PO-DEMO' THEN 'po_manager'
                            ELSE 'po_manager_' || lower(substr(m.pcode, 4)) END;

            FOR pass IN 1..2
                LOOP
                    IF pass = 1 AND random() > borrow_p THEN
                        EXIT;
                    END IF;
                    IF pass = 2 AND random() > 0.50 THEN
                        EXIT;
                    END IF;

                    span := CURRENT_DATE - next_start;
                    EXIT WHEN span < 2;

                    applied := next_start + floor(power(random(), 0.85) * greatest(span - 10, 0))::int;
                    avail := CURRENT_DATE - applied;

                    -- status of the application
                    r := random();
                    IF avail < 10 THEN
                        st := CASE WHEN r < 0.5 THEN 'DRAFT' ELSE 'SUBMITTED' END;
                    ELSIF r < 0.04 THEN st := 'DRAFT';
                    ELSIF r < 0.10 THEN st := 'SUBMITTED';
                    ELSIF r < 0.12 THEN st := 'RETURNED';
                    ELSIF r < 0.17 THEN st := 'REJECTED';
                    ELSIF r < 0.20 THEN st := 'APPROVED';
                    ELSE st := 'DISBURSED';
                    END IF;
                    -- old applications do not sit in an open state for months
                    IF avail >= 45 AND st IN ('DRAFT', 'SUBMITTED', 'RETURNED', 'APPROVED') THEN
                        st := 'DISBURSED';
                    END IF;

                    -- product, tenure, amount
                    r := random();
                    SELECT * INTO prod FROM loan_product
                    WHERE code = CASE WHEN r < 0.40 THEN 'FLAT-MONTHLY'
                                      WHEN r < 0.75 THEN 'DECL-MONTHLY'
                                      ELSE 'FLAT-WEEKLY' END;
                    SELECT tenure INTO n FROM loan_product_tenure
                    WHERE product_id = prod.id ORDER BY random() LIMIT 1;

                    req_amt := round((prod.min_amount
                        + (least(prod.max_amount, CASE WHEN prod.frequency = 'WEEKLY' THEN 30000 ELSE 80000 END)
                            - prod.min_amount) * power(random(), 2)) / 500) * 500;
                    app_amt := NULL;
                    IF st IN ('APPROVED', 'DISBURSED') THEN
                        app_amt := CASE WHEN random() < 0.90 THEN req_amt
                                        ELSE greatest(prod.min_amount, round(req_amt * 0.8 / 500) * 500) END;
                    END IF;
                    eff := coalesce(app_amt, req_amt);

                    -- dates
                    dec_date := applied + 1 + floor(random() * 2)::int;
                    disb := applied + 3 + floor(random() * 5)::int;
                    sub_ts := applied::timestamp + interval '13 hours';
                    dec_ts := dec_date::timestamp + interval '11 hours';
                    reason := CASE st
                                  WHEN 'REJECTED' THEN reject_reasons[1 + floor(random() * 3)::int]
                                  WHEN 'RETURNED' THEN return_reasons[1 + floor(random() * 3)::int]
                                  ELSE NULL END;

                    loan_no := format('%s-%s-%s-%s', m.pcode, m.bcode, extract(year FROM applied)::int,
                                      lpad(nextval('loan_no_seq')::text, 6, '0'));

                    INSERT INTO loan (loan_no, member_id, product_id, branch_id, requested_amount, approved_amount, tenure,
                                      purpose, guarantor_name, guarantor_phone, guarantor_relation, status,
                                      rate_pa, interest_method, frequency, processing_fee_pct, late_fee_pct, grace_days,
                                      applied_by, submitted_at, decided_by, decided_at, decision_reason,
                                      disbursed_by, disbursed_on, disbursement_method, disbursement_ref,
                                      created_at, updated_at, created_by)
                    VALUES (loan_no, m.member_id, prod.id, m.branch_id, req_amt, app_amt, n,
                            purposes[1 + floor(random() * array_length(purposes, 1))::int],
                            male_first[1 + floor(random() * array_length(male_first, 1))::int] || ' '
                                || last_names[1 + floor(random() * array_length(last_names, 1))::int],
                            '01' || (3 + floor(random() * 7))::int || lpad(floor(random() * 100000000)::bigint::text, 8, '0'),
                            relations[1 + floor(random() * array_length(relations, 1))::int],
                            st,
                            prod.rate_pa, prod.interest_method, prod.frequency, prod.processing_fee_pct,
                            prod.late_fee_pct, prod.grace_days,
                            maker,
                            CASE WHEN st <> 'DRAFT' THEN sub_ts END,
                            CASE WHEN st IN ('RETURNED', 'REJECTED', 'APPROVED', 'DISBURSED') THEN decider END,
                            CASE WHEN st IN ('RETURNED', 'REJECTED', 'APPROVED', 'DISBURSED') THEN dec_ts END,
                            reason,
                            CASE WHEN st = 'DISBURSED' THEN 'pksf_admin' END,
                            CASE WHEN st = 'DISBURSED' THEN disb END,
                            CASE WHEN st = 'DISBURSED' THEN (ARRAY['CASH','CASH','MFS','BANK'])[1 + floor(random() * 4)::int] END,
                            NULL,
                            applied::timestamp + interval '9 hours', applied::timestamp + interval '9 hours', 'SYSTEM')
                    RETURNING id INTO loan_id;

                    -- status history (creating a draft writes no event, like the service)
                    IF st <> 'DRAFT' THEN
                        INSERT INTO loan_event (loan_id, from_status, to_status, actor, reason, at)
                        VALUES (loan_id, 'DRAFT', 'SUBMITTED', maker, NULL, sub_ts);
                    END IF;
                    IF st IN ('RETURNED', 'REJECTED', 'APPROVED', 'DISBURSED') THEN
                        INSERT INTO loan_event (loan_id, from_status, to_status, actor, reason, at)
                        VALUES (loan_id, 'SUBMITTED', CASE st WHEN 'DISBURSED' THEN 'APPROVED' ELSE st END,
                                decider, reason, dec_ts);
                    END IF;

                    -- not disbursed: nothing more to build
                    IF st <> 'DISBURSED' THEN
                        EXIT;
                    END IF;

                    INSERT INTO loan_event (loan_id, from_status, to_status, actor, reason, at)
                    VALUES (loan_id, 'APPROVED', 'DISBURSED', 'pksf_admin', NULL, disb::timestamp + interval '10 hours');

                    ---------------------------------------------------------- schedule + repayments
                    ppy := CASE WHEN prod.frequency = 'WEEKLY' THEN 52 ELSE 12 END;
                    i_rate := prod.rate_pa / 100 / ppy;
                    base_p := round(eff / n, 2);
                    int_left := round(eff * prod.rate_pa * n / (100 * ppy), 2);
                    base_i := round(int_left / n, 2);
                    emi := round(eff * i_rate * power(1 + i_rate, n) / (power(1 + i_rate, n) - 1), 2);

                    -- payer type: delinquent share differs per PO and branch
                    d_p := 0.08 + 0.06 * (m.poid % 4) + 0.03 * (m.branch_id % 3);
                    r := random();
                    bh := CASE WHEN r < d_p THEN 'D' WHEN r < d_p + 0.20 THEN 'A' ELSE 'G' END;
                    stop_no := floor(n * (0.15 + 0.5 * random()))::int;

                    bal_prev := eff;
                    all_paid := TRUE;
                    last_paid := NULL;
                    sum_i := 0;
                    sum_tot := 0;
                    out_amt := 0;

                    FOR k IN 1..n
                        LOOP
                            IF prod.interest_method = 'FLAT' THEN
                                IF k = n THEN
                                    p_k := bal_prev;
                                    i_k := int_left;
                                ELSE
                                    p_k := least(base_p, bal_prev);
                                    i_k := least(base_i, int_left);
                                END IF;
                                int_left := int_left - i_k;
                            ELSE
                                i_k := round(bal_prev * i_rate, 2);
                                IF k = n THEN
                                    p_k := bal_prev;
                                ELSE
                                    p_k := least(greatest(emi - i_k, 0), bal_prev);
                                END IF;
                            END IF;
                            bal := bal_prev - p_k;
                            bal_prev := bal;
                            tot := p_k + i_k;
                            due := CASE WHEN prod.frequency = 'WEEKLY' THEN disb + 7 * k
                                        ELSE (disb + make_interval(months => k))::date END;
                            fee := round(tot * prod.late_fee_pct / 100, 2);

                            paid_p := 0; paid_i := 0; paid_f := 0; lf_due := 0;
                            paid_on := NULL;
                            sched_st := 'PENDING';
                            pay_mode := 'NONE';

                            IF due <= CURRENT_DATE THEN
                                IF bh = 'G' THEN
                                    pay_mode := 'ONTIME';
                                ELSIF bh = 'A' THEN
                                    pay_mode := CASE WHEN random() < 0.80 THEN 'ONTIME' ELSE 'LATE' END;
                                ELSIF k <= stop_no THEN
                                    pay_mode := 'ONTIME';
                                ELSIF k = stop_no + 1 AND random() < 0.5 THEN
                                    pay_mode := 'PARTIAL';
                                ELSE
                                    pay_mode := 'UNPAID';
                                END IF;

                                IF pay_mode = 'ONTIME' THEN
                                    paid_on := least(CURRENT_DATE,
                                                     due + floor(random() * (prod.grace_days + 1))::int
                                                         - CASE WHEN random() < 0.3 THEN 1 ELSE 0 END);
                                    paid_p := p_k; paid_i := i_k;
                                ELSIF pay_mode = 'LATE' THEN
                                    paid_on := due + prod.grace_days + 1 + floor(random() * 15)::int;
                                    IF paid_on > CURRENT_DATE THEN
                                        pay_mode := 'UNPAID';
                                        paid_on := NULL;
                                    ELSE
                                        lf_due := fee; paid_f := fee; paid_p := p_k; paid_i := i_k;
                                    END IF;
                                ELSIF pay_mode = 'PARTIAL' THEN
                                    paid_on := due;
                                    part_amt := round(tot * 0.5, 2);
                                    paid_i := least(i_k, part_amt);
                                    paid_p := part_amt - paid_i;
                                END IF;

                                IF pay_mode IN ('UNPAID', 'PARTIAL') AND CURRENT_DATE > due + prod.grace_days THEN
                                    sched_st := 'OVERDUE';
                                    lf_due := fee;
                                END IF;
                                IF pay_mode IN ('ONTIME', 'LATE') THEN
                                    sched_st := 'PAID';
                                END IF;
                            END IF;

                            INSERT INTO loan_schedule (loan_id, installment_no, due_date, principal_due, interest_due,
                                                       total_due, outstanding, paid_amount, status, late_fee_due,
                                                       paid_fee, paid_interest, paid_principal, created_at, updated_at,
                                                       created_by)
                            VALUES (loan_id, k, due, p_k, i_k, tot, bal, paid_f + paid_i + paid_p, sched_st, lf_due,
                                    paid_f, paid_i, paid_p,
                                    disb::timestamp + interval '10 hours', coalesce(paid_on, disb)::timestamp + interval '12 hours',
                                    'SYSTEM');

                            IF paid_f + paid_i + paid_p > 0 THEN
                                r := random();
                                pay_method := CASE WHEN r < 0.60 THEN 'CASH' WHEN r < 0.90 THEN 'MFS' ELSE 'BANK' END;
                                INSERT INTO repayment (loan_id, receipt_no, type, amount, paid_on, method, reference,
                                                       received_by, created_at, updated_at, created_by)
                                VALUES (loan_id,
                                        'RCP-' || extract(year FROM paid_on)::int || '-' || lpad(nextval('receipt_no_seq')::text, 8, '0'),
                                        'PAYMENT', paid_f + paid_i + paid_p, paid_on, pay_method,
                                        CASE WHEN pay_method = 'MFS' THEN 'TRX' || lpad(floor(random() * 1000000000)::bigint::text, 9, '0') END,
                                        maker, paid_on::timestamp + interval '12 hours',
                                        paid_on::timestamp + interval '12 hours', 'SYSTEM')
                                RETURNING id INTO rep_id;

                                INSERT INTO repayment_allocation (repayment_id, installment_no, fee_part, interest_part, principal_part)
                                VALUES (rep_id, k, paid_f, paid_i, paid_p);

                                last_paid := greatest(coalesce(last_paid, paid_on), paid_on);
                            END IF;

                            all_paid := all_paid AND sched_st = 'PAID';
                            sum_i := sum_i + i_k;
                            sum_tot := sum_tot + tot;
                            out_amt := out_amt + tot + lf_due - paid_p - paid_i - paid_f;
                        END LOOP;

                    final_st := CASE WHEN all_paid THEN 'CLOSED' ELSE 'DISBURSED' END;
                    UPDATE loan
                    SET total_interest     = sum_i,
                        total_payable      = sum_tot,
                        processing_fee     = round(eff * prod.processing_fee_pct / 100, 2),
                        outstanding_amount = CASE WHEN all_paid THEN 0 ELSE out_amt END,
                        status             = final_st,
                        updated_at         = coalesce(last_paid, disb)::timestamp + interval '12 hours'
                    WHERE id = loan_id;

                    IF all_paid THEN
                        INSERT INTO loan_event (loan_id, from_status, to_status, actor, reason, at)
                        VALUES (loan_id, 'DISBURSED', 'CLOSED', maker, NULL, last_paid::timestamp + interval '12 hours');
                        -- the member may borrow again a little after the loan is closed
                        next_start := last_paid + 7;
                    ELSE
                        EXIT;
                    END IF;
                END LOOP;
        END LOOP;
END
$$;
