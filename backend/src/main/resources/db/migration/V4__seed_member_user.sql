INSERT INTO users (
    username,
    email,
    password_hash,
    role,
    enabled,
    created_by
)
VALUES (
           'member',
           'member@abc.com',
           '$2a$10$4Q2ms.j2ndbhw38ayLAvi.Dg.shf2DumbqJEqMP38jbrX2OAcKjtK',
           'MEMBER',
           TRUE,
           'SYSTEM'
       );