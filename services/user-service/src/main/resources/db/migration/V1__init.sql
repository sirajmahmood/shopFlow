CREATE TABLE users (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email          VARCHAR(255)  NOT NULL,
    password_hash  VARCHAR(255)  NOT NULL,
    full_name      VARCHAR(255)  NOT NULL,
    role           VARCHAR(32)   NOT NULL DEFAULT 'CUSTOMER',
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    enabled        BOOLEAN       NOT NULL DEFAULT true
);

CREATE UNIQUE INDEX uk_users_email ON users (lower(email));

ALTER TABLE users
    ADD CONSTRAINT chk_users_role CHECK (role IN ('CUSTOMER', 'ADMIN'));
