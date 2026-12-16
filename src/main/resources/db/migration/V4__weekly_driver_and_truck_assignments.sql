-- Drivers and trucks were booked per shift number (0-13) without a week, so a booking
-- made in one week blocked the same shift in every following week.
ALTER TABLE deliveries.driver_assignments ADD COLUMN week_start date;
ALTER TABLE deliveries.truck_schedule ADD COLUMN week_start date;

-- Existing bookings belong to the week in which the migration runs
UPDATE deliveries.driver_assignments SET week_start = CURRENT_DATE - EXTRACT(DOW FROM CURRENT_DATE)::integer;
UPDATE deliveries.truck_schedule SET week_start = CURRENT_DATE - EXTRACT(DOW FROM CURRENT_DATE)::integer;

ALTER TABLE deliveries.driver_assignments
    ALTER COLUMN week_start SET NOT NULL,
    DROP CONSTRAINT driver_assignments_pkey,
    ADD CONSTRAINT driver_assignments_pkey PRIMARY KEY (branch_id, week_start, shift_num, driver_name);
ALTER TABLE deliveries.truck_schedule
    ALTER COLUMN week_start SET NOT NULL,
    DROP CONSTRAINT truck_schedule_pkey,
    ADD CONSTRAINT truck_schedule_pkey PRIMARY KEY (license_plate, week_start, shift_number);
