ALTER TABLE users
    DROP CONSTRAINT IF EXISTS uk_users_phone_code_phone_number,
    DROP COLUMN IF EXISTS phone_number,
    DROP COLUMN IF EXISTS phone_code;
