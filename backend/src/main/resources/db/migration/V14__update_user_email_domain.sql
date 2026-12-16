-- Move seeded user emails from @abc.com to @pksf.org
UPDATE users
SET email = REPLACE(email, '@abc.com', '@pksf.org')
WHERE email LIKE '%@abc.com';
