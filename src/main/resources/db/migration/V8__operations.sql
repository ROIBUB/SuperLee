CREATE SCHEMA operations;

-- What was done in the system, by whom and when
CREATE TABLE operations.activity_log (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    occurred_at timestamptz NOT NULL DEFAULT now(),
    username character varying(100) NOT NULL,
    branch_id integer,
    module text NOT NULL CHECK (module IN ('EMPLOYEES', 'SHIFTS', 'INVENTORY', 'SUPPLIERS', 'ORDERS', 'DELIVERIES')),
    entity_id text,
    summary text NOT NULL
);
CREATE INDEX activity_log_time_idx ON operations.activity_log (occurred_at DESC);

-- A notification describes a situation that needs attention. It is resolved when the situation ends.
CREATE TABLE operations.notifications (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type text NOT NULL,
    subject text NOT NULL,
    branch_id integer,
    title text NOT NULL,
    message text NOT NULL,
    link text NOT NULL,
    amount integer NOT NULL DEFAULT 1,
    created_at timestamptz NOT NULL DEFAULT now(),
    resolved_at timestamptz
);
CREATE UNIQUE INDEX notifications_open_idx ON operations.notifications (type, subject) WHERE resolved_at IS NULL;

CREATE TABLE operations.notification_reads (
    notification_id bigint NOT NULL REFERENCES operations.notifications (id) ON DELETE CASCADE,
    username character varying(100) NOT NULL REFERENCES employees.employees (username) ON DELETE CASCADE,
    PRIMARY KEY (notification_id, username)
);

-- Exists only in a database that was filled with demo data. Without it the demo reset refuses to run.
CREATE TABLE operations.demo_marker (
    singleton boolean PRIMARY KEY DEFAULT true CHECK (singleton),
    loaded_at timestamptz NOT NULL DEFAULT now()
);

-- Whether employees may still change their availability was kept only in memory
ALTER TABLE employees.branches ADD COLUMN availability_open boolean NOT NULL DEFAULT true;

-- The old key (product, price, day) rejected a price that returned on the same day,
-- and did not tell which of two prices of one day is the current one.
DO $$ DECLARE branch text;
BEGIN
    FOR branch IN SELECT nspname FROM pg_namespace WHERE nspname ~ '^branch_[0-9]+$' LOOP
        EXECUTE format('ALTER TABLE %I.price_history DROP CONSTRAINT price_history_pkey', branch);
        EXECUTE format('ALTER TABLE %I.price_history ADD COLUMN id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY', branch);
        EXECUTE format('CREATE INDEX price_history_product_idx ON %I.price_history (product_id, start_date, id)', branch);
        EXECUTE format('CREATE INDEX items_product_idx ON %I.items (product_id)', branch);
    END LOOP;
END $$;
