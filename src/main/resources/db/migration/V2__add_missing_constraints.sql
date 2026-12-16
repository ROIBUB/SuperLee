-- Tables that had no primary key in the academic schema
ALTER TABLE branch_1.price_history ADD CONSTRAINT price_history_pkey PRIMARY KEY (product_id, price, start_date);
ALTER TABLE deliveries.deliveries ADD CONSTRAINT deliveries_pkey PRIMARY KEY (id);
ALTER TABLE deliveries.delivery_reports ADD CONSTRAINT delivery_reports_pkey PRIMARY KEY (delivery_id);
ALTER TABLE deliveries.order_reports ADD CONSTRAINT order_reports_pkey PRIMARY KEY (report_id);
ALTER TABLE deliveries.driver_assignments ADD CONSTRAINT driver_assignments_pkey PRIMARY KEY (branch_id, shift_num, driver_name);
ALTER TABLE deliveries.truck_schedule ADD CONSTRAINT truck_schedule_pkey PRIMARY KEY (license_plate, shift_number);

-- Columns whose type did not match the values written by the data layer
ALTER TABLE deliveries.deliveries
    ALTER COLUMN departure_time TYPE time USING departure_time::time,
    ALTER COLUMN arrival_time TYPE time USING arrival_time::time;
ALTER TABLE deliveries.truck_schedule
    ALTER COLUMN assigned_delivery_id TYPE integer USING assigned_delivery_id::integer;
ALTER TABLE employees.branches
    ALTER COLUMN shipping_area TYPE integer USING shipping_area::integer;

-- References between the delivery tables
ALTER TABLE deliveries.deliveries
    ADD CONSTRAINT deliveries_branch_fk FOREIGN KEY (branch_id) REFERENCES employees.branches (branch_id),
    ADD CONSTRAINT deliveries_truck_fk FOREIGN KEY (truck_license) REFERENCES deliveries.trucks (license_plate);
ALTER TABLE deliveries.delivery_reports
    ADD CONSTRAINT delivery_reports_delivery_fk FOREIGN KEY (delivery_id) REFERENCES deliveries.deliveries (id) ON DELETE CASCADE;
ALTER TABLE deliveries.order_reports
    ADD CONSTRAINT order_reports_delivery_fk FOREIGN KEY (delivery_id) REFERENCES deliveries.deliveries (id) ON DELETE CASCADE,
    ADD CONSTRAINT order_reports_request_fk FOREIGN KEY (branch_id, order_id) REFERENCES deliveries.delivery_requests (branch_id, order_id);
ALTER TABLE deliveries.truck_schedule
    ADD CONSTRAINT truck_schedule_truck_fk FOREIGN KEY (license_plate) REFERENCES deliveries.trucks (license_plate) ON DELETE CASCADE;

-- An order can be placed on one delivery only
ALTER TABLE deliveries.order_reports ADD CONSTRAINT order_reports_order_unique UNIQUE (branch_id, order_id);
