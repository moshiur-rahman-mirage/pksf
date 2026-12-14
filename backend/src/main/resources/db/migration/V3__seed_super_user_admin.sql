INSERT INTO users (
    username,
    email,
    password_hash,
    role,
    enabled,
    created_by
)
VALUES (
           'moshiur',
           'moshiur@abc.com',
           '$2a$10$eyD6no8jpqHOHLQnRxf1r.jwYWAo6PYKGEUSgh.fdjfq0VP//1lNy',
           'SUPER_ADMIN',
           TRUE,
           'SYSTEM'
       );