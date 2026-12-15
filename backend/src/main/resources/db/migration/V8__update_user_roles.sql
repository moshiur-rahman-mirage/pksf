-- Replace the old role set with the SRS roles.
-- Old -> new: ADMIN -> PKSF_ADMIN, PO_ADMIN -> PO_MANAGER,
--             BRANCH_MANAGER -> FIELD_OFFICER, MEMBER -> PKSF_VIEWER (read-only).
ALTER TABLE users DROP CONSTRAINT chk_users_role;

UPDATE users
SET role = CASE role
               WHEN 'ADMIN'          THEN 'PKSF_ADMIN'
               WHEN 'PO_ADMIN'       THEN 'PO_MANAGER'
               WHEN 'BRANCH_MANAGER' THEN 'FIELD_OFFICER'
               WHEN 'MEMBER'         THEN 'PKSF_VIEWER'
               ELSE role
    END;

ALTER TABLE users ALTER COLUMN role SET DEFAULT 'PKSF_VIEWER';

ALTER TABLE users
    ADD CONSTRAINT chk_users_role CHECK (role IN (
        'SUPER_ADMIN',
        'PKSF_ADMIN',
        'PKSF_VIEWER',
        'PO_MANAGER',
        'FIELD_OFFICER',
        'AUDITOR'
    ));
