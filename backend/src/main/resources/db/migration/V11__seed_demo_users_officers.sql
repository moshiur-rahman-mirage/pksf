-- Demo data for development. All users share the password: Password@123
-- (bcrypt hash below). Remove or skip this migration in production.

-- 1. PO and branches
INSERT INTO po (code, name, email, type, district, division, status, joined_on, credit_limit, created_by)
VALUES ('PO-DEMO', 'Demo Microfinance Foundation', 'info@demo-po.org', 'MFI',
        'Dhaka', 'Dhaka', 'ACTIVE', DATE '2024-01-01', 5000000.00, 'SYSTEM');

INSERT INTO branch (po_id, code, name, address, opened_on, status, created_by)
VALUES ((SELECT id FROM po WHERE code = 'PO-DEMO'), 'BR-DHK-01', 'Mirpur Branch',
        'Mirpur-10, Dhaka', DATE '2024-02-01', 'ACTIVE', 'SYSTEM'),
       ((SELECT id FROM po WHERE code = 'PO-DEMO'), 'BR-DHK-02', 'Savar Branch',
        'Savar Bazar, Dhaka', DATE '2024-06-01', 'ACTIVE', 'SYSTEM'),
       ((SELECT id FROM po WHERE code = 'PO-DEMO'), 'BR-DHK-03', 'Old Closed Branch',
        'Gazipur', DATE '2023-01-01', 'INACTIVE', 'SYSTEM');

-- 2. Users, one or more per role
INSERT INTO users (username, email, password_hash, role, enabled, created_by)
VALUES ('pksf_admin',   'pksf_admin@abc.com',   '$2a$10$FKDX8xJZ95n28abqgS7LduaDj9FYfTvz097GjTxf0/xcidF0OQaum', 'PKSF_ADMIN',    TRUE,  'SYSTEM'),
       ('pksf_viewer',  'pksf_viewer@abc.com',  '$2a$10$FKDX8xJZ95n28abqgS7LduaDj9FYfTvz097GjTxf0/xcidF0OQaum', 'PKSF_VIEWER',   TRUE,  'SYSTEM'),
       ('auditor',      'auditor@abc.com',      '$2a$10$FKDX8xJZ95n28abqgS7LduaDj9FYfTvz097GjTxf0/xcidF0OQaum', 'AUDITOR',       TRUE,  'SYSTEM'),
       ('po_manager',   'po_manager@abc.com',   '$2a$10$FKDX8xJZ95n28abqgS7LduaDj9FYfTvz097GjTxf0/xcidF0OQaum', 'PO_MANAGER',    TRUE,  'SYSTEM'),
       ('officer_rina',  'rina@abc.com',        '$2a$10$FKDX8xJZ95n28abqgS7LduaDj9FYfTvz097GjTxf0/xcidF0OQaum', 'FIELD_OFFICER', TRUE,  'SYSTEM'),
       ('officer_karim', 'karim@abc.com',       '$2a$10$FKDX8xJZ95n28abqgS7LduaDj9FYfTvz097GjTxf0/xcidF0OQaum', 'FIELD_OFFICER', TRUE,  'SYSTEM'),
       ('officer_salma', 'salma@abc.com',       '$2a$10$FKDX8xJZ95n28abqgS7LduaDj9FYfTvz097GjTxf0/xcidF0OQaum', 'FIELD_OFFICER', TRUE,  'SYSTEM'),
       ('officer_jamal', 'jamal@abc.com',       '$2a$10$FKDX8xJZ95n28abqgS7LduaDj9FYfTvz097GjTxf0/xcidF0OQaum', 'FIELD_OFFICER', FALSE, 'SYSTEM'),
       -- FIELD_OFFICER user with no officer profile yet: use it to test POST /branches/{id}/officers
       ('officer_new',   'officer_new@abc.com', '$2a$10$FKDX8xJZ95n28abqgS7LduaDj9FYfTvz097GjTxf0/xcidF0OQaum', 'FIELD_OFFICER', TRUE,  'SYSTEM');

-- 3. Field officers linked to a user and a branch
INSERT INTO field_officer (user_id, branch_id, employee_code, full_name, phone, joined_on, status, created_by)
VALUES ((SELECT id FROM users  WHERE username = 'officer_rina'),
        (SELECT id FROM branch WHERE code = 'BR-DHK-01'),
        'EMP-001', 'Rina Akter',  '+8801711000001', DATE '2024-03-01', 'ACTIVE',   'SYSTEM'),
       ((SELECT id FROM users  WHERE username = 'officer_karim'),
        (SELECT id FROM branch WHERE code = 'BR-DHK-01'),
        'EMP-002', 'Karim Hossain', '+8801711000002', DATE '2024-04-15', 'ACTIVE', 'SYSTEM'),
       ((SELECT id FROM users  WHERE username = 'officer_salma'),
        (SELECT id FROM branch WHERE code = 'BR-DHK-02'),
        'EMP-003', 'Salma Begum', '+8801711000003', DATE '2024-07-01', 'ACTIVE',   'SYSTEM'),
       ((SELECT id FROM users  WHERE username = 'officer_jamal'),
        (SELECT id FROM branch WHERE code = 'BR-DHK-02'),
        'EMP-004', 'Jamal Uddin', '+8801711000004', DATE '2024-08-01', 'INACTIVE', 'SYSTEM');
