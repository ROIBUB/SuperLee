-- "Driver" is a role. The licences a driver holds are a separate attribute.
-- Before, every licence was its own role (Driver_A ... Driver_D).
CREATE TABLE employees.driver_licenses (
    username character varying(100) NOT NULL REFERENCES employees.employees (username) ON DELETE CASCADE,
    license text NOT NULL CHECK (license IN ('A', 'B', 'C', 'C1', 'D')),
    PRIMARY KEY (username, license)
);

-- Every installation has the default roles, also one that starts empty
INSERT INTO employees.roles (role_name)
VALUES ('ShiftManager'), ('Cashier'), ('StoreKeeper'), ('Driver'), ('DriverManager'), ('HrManager'),
       ('WarehouseManager'), ('StoreManager')
ON CONFLICT DO NOTHING;

INSERT INTO employees.driver_licenses (username, license)
SELECT username, substring(role FROM 8) FROM employees.employee_roles WHERE role ~ '^Driver_[A-D]$';

INSERT INTO employees.employee_roles (username, role)
SELECT DISTINCT username, 'Driver' FROM employees.employee_roles WHERE role ~ '^Driver_[A-D]$'
ON CONFLICT DO NOTHING;

INSERT INTO employees.employee_availability (username, branch_id, week_start, shift_id, role)
SELECT DISTINCT username, branch_id, week_start, shift_id, 'Driver'
FROM employees.employee_availability WHERE role ~ '^Driver_[A-D]$'
ON CONFLICT DO NOTHING;

-- A shift that needed one driver per licence needs as many drivers as before
INSERT INTO employees.shift_requirements (branch_id, week_start, shift_id, role, required_amount)
SELECT branch_id, week_start, shift_id, 'Driver', SUM(required_amount)
FROM employees.shift_requirements WHERE role ~ '^Driver_[A-D]$'
GROUP BY branch_id, week_start, shift_id
ON CONFLICT DO NOTHING;

INSERT INTO employees.assigned_employees (branch_id, week_start, shift_id, username, role, start_time, end_time)
SELECT branch_id, week_start, shift_id, username, 'Driver', MIN(start_time), MAX(end_time)
FROM employees.assigned_employees WHERE role ~ '^Driver_[A-D]$'
GROUP BY branch_id, week_start, shift_id, username
ON CONFLICT DO NOTHING;

DELETE FROM employees.assigned_employees WHERE role ~ '^Driver_[A-D]$';
DELETE FROM employees.shift_requirements WHERE role ~ '^Driver_[A-D]$';
DELETE FROM employees.employee_availability WHERE role ~ '^Driver_[A-D]$';
DELETE FROM employees.employee_roles WHERE role ~ '^Driver_[A-D]$';
DELETE FROM employees.roles WHERE role_name ~ '^Driver_[A-D]$';

-- The application ignored the stored licence and derived it from the maximum weight.
-- From now on the stored value counts, so it is set to the rule that was really applied.
UPDATE deliveries.trucks SET required_license = CASE WHEN max_weight < 12000 THEN 'A' ELSE 'C1' END;
ALTER TABLE deliveries.trucks
    ALTER COLUMN required_license SET NOT NULL,
    ADD CONSTRAINT trucks_required_license_check CHECK (required_license IN ('A', 'B', 'C', 'C1', 'D'));
