ALTER TABLE users
    ADD COLUMN email VARCHAR(255),
    ADD CONSTRAINT uk_users_email UNIQUE (email);

ALTER TABLE users
    ALTER COLUMN phone_number DROP NOT NULL,
    ALTER COLUMN phone_code DROP NOT NULL,
    ALTER COLUMN phone_code DROP DEFAULT;
