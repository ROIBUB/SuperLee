-- Passwords were stored as plain text. Every existing one is replaced by its BCrypt hash,
-- and the constraint makes sure that only hashes can be stored from now on.
CREATE EXTENSION IF NOT EXISTS pgcrypto WITH SCHEMA public;

UPDATE employees.employees
SET password = public.crypt(password, public.gen_salt('bf', 10))
WHERE password !~ '^\$2[aby]\$[0-9]{2}\$.{53}$';

ALTER TABLE employees.employees
    ALTER COLUMN password SET NOT NULL,
    ADD CONSTRAINT employees_password_is_hashed CHECK (password ~ '^\$2[aby]\$[0-9]{2}\$.{53}$'),
    ADD COLUMN full_name character varying(100),
    -- A demo account cannot change its password or the system settings
    ADD COLUMN is_demo boolean NOT NULL DEFAULT false;

-- Refresh tokens are opaque and only their hash is stored
CREATE TABLE employees.refresh_tokens (
    token_hash text PRIMARY KEY,
    username character varying(100) NOT NULL REFERENCES employees.employees (username) ON DELETE CASCADE,
    created_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL
);
CREATE INDEX refresh_tokens_username_idx ON employees.refresh_tokens (username);
