-- Makes the demo data look like a real chain. Runs once, right after demo_data.sql, and only for the demo.
-- Every person, company and number below is fictitious.

CREATE OR REPLACE FUNCTION pg_temp.week(weeks integer) RETURNS date AS
$$ SELECT CURRENT_DATE - EXTRACT(DOW FROM CURRENT_DATE)::integer + 7 * weeks $$ LANGUAGE sql;

-- Accounts -----------------------------------------------------------------------------------------------------------

-- The demo people have one job each
DELETE FROM employees.employee_roles WHERE username = 'noa.levi' AND role <> 'HrManager';
DELETE FROM employees.driver_licenses WHERE username = 'noa.levi';
UPDATE employees.employees SET is_shift_manager = false WHERE username = 'noa.levi';

INSERT INTO employees.employees (username, full_name, password, branch_id, is_logged_in, bank_account, is_shift_manager, is_hr_manager,
                                 hourly_salary, start_contract, end_contract, is_demo)
VALUES ('admin', 'Demo Administrator', public.crypt('admin', public.gen_salt('bf', 10)), 0, false, 'DEMO-000', false, true, 90,
        CURRENT_DATE - 400, CURRENT_DATE + 700, true);
INSERT INTO employees.employee_roles (username, role) VALUES ('admin', 'HrManager'), ('admin', 'DriverManager'), ('admin', 'StoreManager');

UPDATE employees.employees SET bank_account = 'DEMO-' || lpad((100 + abs(hashtext(username)) % 900)::text, 3, '0'),
                               hourly_salary = hourly_salary + abs(hashtext(username)) % 12,
                               start_contract = start_contract - abs(hashtext(username)) % 700,
                               end_contract = CASE WHEN fired_date IS NULL THEN end_contract + abs(hashtext(username)) % 300 ELSE end_contract END
WHERE username <> 'admin';

UPDATE employees.branches SET city = 'Be''er Sheva', phone = '08-555-0140', contact_name = 'Maya Cohen' WHERE branch_id = 0;
UPDATE employees.branches SET phone = '03-555-0170', contact_name = 'Eitan Rosen' WHERE branch_id = 1;

UPDATE deliveries.trucks t SET model = v.model, truck_weight = v.weight
FROM (VALUES ('71-204-38', 'Box truck 10 t', 3500), ('71-205-38', 'Refrigerated van 8 t', 3000), ('82-310-41', 'Refrigerated truck 20 t', 7200),
             ('82-311-41', 'Box truck 12 t', 4800), ('73-118-52', 'Box truck 10 t', 3500), ('73-119-52', 'Refrigerated van 8 t', 3000),
             ('85-402-67', 'Refrigerated truck 20 t', 7200), ('85-403-67', 'Box truck 12 t', 4800)) AS v (plate, model, weight)
WHERE t.license_plate = v.plate;

-- Stock, suppliers and history of both branches ----------------------------------------------------------------------

DO $$
DECLARE
    b integer; i integer; d integer; n integer; new_order integer; new_sale integer; new_delivery integer; weight double precision;
    supplier integer; driver text; truck text; city text; day date; shift integer;
BEGIN
    PERFORM setseed(0.42);
    FOR b IN 0..1 LOOP
        PERFORM set_config('search_path', 'branch_' || b || ', deliveries, employees, public', true);
        SELECT br.city INTO city FROM employees.branches br WHERE br.branch_id = b;

        UPDATE categories c SET name = v.name FROM (VALUES (34, 'Fabric Softener'), (36, 'Chocolate'), (7, 'Yoghurt'), (26, 'Liquid Soap')) AS v (id, name)
        WHERE c.id = v.id;

        CREATE TEMP TABLE IF NOT EXISTS goods (id integer, name text, maker text, price numeric, minimum integer, store integer, warehouse integer) ON COMMIT DROP;
        DELETE FROM goods;
        INSERT INTO goods VALUES
            (1, 'Fresh Milk 1L', 'Green Valley Dairy', 6.90, 40, 38, 60), (2, 'Hard Cheese 200g', 'Green Valley Dairy', 18.50, 20, 16, 12),
            (3, 'Strawberry Yoghurt', 'Green Valley Dairy', 4.20, 30, 9, 8), (4, 'Family Shampoo', 'PureLeaf', 21.90, 15, 14, 18),
            (5, 'Liquid Detergent', 'Brightly', 34.90, 12, 8, 16), (6, 'Salted Chips', 'Crunch & Co', 7.50, 35, 28, 40),
            (7, 'Fresh Milk 2L', 'Green Valley Dairy', 12.90, 25, 18, 22), (8, 'Sliced Cheese', 'Green Valley Dairy', 14.90, 24, 5, 6),
            (9, 'Peach Yoghurt', 'Green Valley Dairy', 4.20, 30, 22, 30), (10, 'Kids Shampoo', 'PureLeaf', 19.90, 10, 9, 8),
            (11, 'Detergent Powder', 'Brightly', 39.90, 10, 7, 9), (12, 'Family Chips 500g', 'Crunch & Co', 16.90, 18, 12, 14),
            (13, 'Whitening Toothpaste', 'PureLeaf', 13.90, 20, 4, 7), (14, 'Liquid Soap 250ml', 'PureLeaf', 11.90, 16, 15, 20),
            (15, 'Lemon Dish Soap', 'Brightly', 9.90, 18, 14, 22), (16, 'Sour Cream 250ml', 'Green Valley Dairy', 5.50, 28, 20, 26),
            (17, 'Butter 200g', 'Green Valley Dairy', 9.50, 22, 18, 15), (18, 'Fabric Softener 1L', 'Brightly', 15.90, 12, 0, 0),
            (19, 'Chocolate Bar', 'Carmel Sweets', 8.90, 30, 26, 45), (20, 'Orange Juice 1L', 'Sunny Grove', 12.50, 24, 17, 5),
            (21, 'Sparkling Cola 1L', 'Sunny Grove', 7.90, 36, 30, 48);
        IF b = 1 THEN
            UPDATE goods SET store = CASE id WHEN 5 THEN 2 WHEN 18 THEN 6 WHEN 1 THEN 12 ELSE store END,
                             warehouse = CASE id WHEN 5 THEN 3 WHEN 18 THEN 14 WHEN 1 THEN 20 WHEN 8 THEN 30 ELSE warehouse END;
        END IF;

        UPDATE products p SET product_name = g.name, manufacturer = g.maker, base_price = g.price, min_quantity = g.minimum,
                              quantity_in_store = g.store, quantity_in_warehouse = g.warehouse
        FROM goods g WHERE g.id = p.id;
        DELETE FROM items;
        -- Three batches of every product, with different expiry dates
        INSERT INTO items (product_id, location, buy_price, exp_date)
        SELECT g.id, place.name, round(g.price * 0.6, 2), CURRENT_DATE + 14 + (g.id * 5) + (unit % 3) * 21
        FROM goods g CROSS JOIN LATERAL (VALUES ('STORE', g.store), ('WAREHOUSE', g.warehouse)) AS place (name, amount)
        CROSS JOIN LATERAL generate_series(1, place.amount) unit;

        DELETE FROM defective_items;
        INSERT INTO defective_items (item_id, product_id, defect_type, description, defect_date) VALUES
            (9001, 9, 'Damaged packaging', 'The seal was open on arrival', CURRENT_DATE - 2),
            (9002, 1, 'Spoiled', 'The cooling chain was interrupted', CURRENT_DATE - 5),
            (9003, 5, 'Leaking', 'The cap does not close', CURRENT_DATE - 9);

        DELETE FROM discounts;
        DELETE FROM price_history;
        INSERT INTO price_history (product_id, price, start_date) SELECT id, round(price * 0.94, 2), CURRENT_DATE - 120 FROM goods;
        INSERT INTO price_history (product_id, price, start_date) SELECT id, price, CURRENT_DATE - 45 FROM goods;
        INSERT INTO discounts (start_date, end_date, percent, target_id, target_type, activated) VALUES
            (CURRENT_DATE - 3, CURRENT_DATE + 11, 10, 15, 'CATEGORY', true),
            (CURRENT_DATE - 6, CURRENT_DATE + 8, 20, 4, 'PRODUCT', true),
            (CURRENT_DATE + 5, CURRENT_DATE + 19, 15, 38, 'CATEGORY', false);
        INSERT INTO price_history (product_id, price, start_date) SELECT id, round(price * 0.9, 2), CURRENT_DATE - 3 FROM goods WHERE id IN (6, 12, 19);
        INSERT INTO price_history (product_id, price, start_date) SELECT id, round(price * 0.8, 2), CURRENT_DATE - 6 FROM goods WHERE id = 4;

        UPDATE suppliers s SET supplier_name = v.name
        FROM (VALUES (1, 'Green Valley Dairy'), (2, 'Home & Table Wholesale'), (3, 'Coastal Fresh Foods'), (4, 'Galilee Distribution'), (5, 'Express Grocery Supply')) AS v (id, name)
        WHERE s.supplier_id = v.id;
        -- A supplier sells below the price in the store
        UPDATE supplier_product_prices sp SET base_price = round((g.price * (0.52 + 0.03 * sp.supplier_id))::numeric, 2) FROM goods g WHERE g.id = sp.product_id;
        DELETE FROM supplier_product_discount;
        INSERT INTO supplier_product_discount (supplier_id, product_id, min_quantity_for_discount, discount_percent) VALUES
            (1, 1, 100, 5), (1, 1, 200, 8), (2, 4, 40, 6), (2, 6, 120, 10), (3, 17, 60, 5), (4, 19, 100, 7), (4, 21, 150, 12), (5, 1, 150, 9);

        UPDATE supply_orders SET order_date = LEAST(order_date, CURRENT_DATE), arrival_date = CASE WHEN arrival_date IS NOT NULL THEN CURRENT_DATE - 1 END;
        UPDATE supply_order_lines SET product_id = 20 WHERE product_id = 22;
        UPDATE supply_order_lines l SET product_name = g.name, quantity = LEAST(l.quantity * 4 + 20, 160) FROM goods g WHERE g.id = l.product_id;
        UPDATE periodic_order_lines l SET product_name = g.name, quantity = l.quantity * 4 FROM goods g WHERE g.id = l.product_id;
        UPDATE supply_order_lines l SET unit_price = sp.base_price FROM supply_orders o JOIN supplier_product_prices sp USING (supplier_id)
        WHERE o.order_id = l.order_id AND sp.product_id = l.product_id;
        UPDATE periodic_order_lines l SET unit_price = sp.base_price FROM periodic_orders o JOIN supplier_product_prices sp USING (supplier_id)
        WHERE o.id = l.order_id AND sp.product_id = l.product_id;
        UPDATE periodic_orders SET last_supplied = CURRENT_DATE - 4 WHERE last_supplied IS NOT NULL;
        UPDATE deliveries.delivery_requests r SET total_weight =
            (SELECT COALESCE(SUM(p.unit_weight * l.quantity), 0) FROM supply_order_lines l JOIN products p ON p.id = l.product_id WHERE l.order_id = r.order_id)
        WHERE r.branch_id = b;
        -- Expected load per weekday, as the application calculates it from the periodic orders
        UPDATE deliveries.estimate_weekly_weight e SET total_weight = COALESCE(
            (SELECT SUM(p.unit_weight * l.quantity) FROM periodic_orders o JOIN periodic_order_lines l ON l.order_id = o.id JOIN products p ON p.id = l.product_id
             WHERE e.day = ANY (string_to_array(o.supply_days, ','))), 0) WHERE e.branch_id = b;

        -- Sales of the last six weeks, more of them before the weekend
        DELETE FROM sale_order_lines;
        DELETE FROM sale_orders;
        FOR d IN REVERSE 41..0 LOOP
            n := 2 + (random() * 2)::integer + CASE WHEN EXTRACT(DOW FROM CURRENT_DATE - d) IN (4, 5) THEN 2 ELSE 0 END;
            FOR i IN 1..n LOOP
                INSERT INTO sale_orders (order_date, total_cost) VALUES (CURRENT_DATE - d, 0) RETURNING order_id INTO new_sale;
                INSERT INTO sale_order_lines (order_id, product_id, product_name, quantity, unit_price)
                SELECT new_sale, g.id, g.name, 1 + (random() * 3)::integer, g.price FROM goods g WHERE g.id <> 18 ORDER BY random() * g.price LIMIT 2 + (random() * 3)::integer;
                UPDATE sale_orders o SET total_cost = (SELECT round(SUM(l.quantity * l.unit_price)::numeric * 0.6, 2) FROM sale_order_lines l WHERE l.order_id = new_sale)
                WHERE o.order_id = new_sale;
            END LOOP;
        END LOOP;

        -- Deliveries of the last two weeks with the orders they brought
        FOR i IN REVERSE 9..1 LOOP
            day := CURRENT_DATE - (i * 1.5)::integer;
            supplier := 1 + i % 5;
            shift := EXTRACT(DOW FROM day)::integer * 2 + i % 2;
            INSERT INTO supply_orders (supplier_id, order_date, order_status, arrival_date, order_type)
            VALUES (supplier, day - 2, 'Received', day, CASE i % 3 WHEN 0 THEN 'PERIODIC' WHEN 1 THEN 'SHORTAGE' ELSE 'MANUAL' END) RETURNING order_id INTO new_order;
            INSERT INTO supply_order_lines (order_id, product_id, product_name, quantity, unit_price)
            SELECT new_order, g.id, g.name, 12 + (random() * 24)::integer, sp.base_price
            FROM supplier_product_prices sp JOIN goods g ON g.id = sp.product_id WHERE sp.supplier_id = supplier ORDER BY random() LIMIT 3;
            SELECT SUM(p.unit_weight * l.quantity) INTO weight FROM supply_order_lines l JOIN products p ON p.id = l.product_id WHERE l.order_id = new_order;
            SELECT l.username INTO driver FROM employees.driver_licenses l JOIN employees.employees e USING (username)
            WHERE l.license = 'A' AND e.branch_id = b AND e.fired_date IS NULL ORDER BY hashtext(l.username || i) LIMIT 1;
            truck := (ARRAY['71-204-38', '71-205-38', '73-118-52', '73-119-52'])[1 + (i + b) % 4];
            INSERT INTO deliveries.delivery_requests (branch_id, order_id, supplier_id, suppliers_supply_days, shipment_area, order_date, total_weight, status, order_type)
            SELECT b, new_order, s.supplier_id, (SELECT string_agg(sd.day_of_week, ',') FROM supplier_supply_days sd WHERE sd.supplier_id = s.supplier_id),
                   s.shipment_area, day, weight, 'ARRIVED', o.order_type FROM supply_orders o JOIN suppliers s USING (supplier_id) WHERE o.order_id = new_order;
            INSERT INTO deliveries.deliveries (delivery_day, delivery_date, departure_time, arrival_time, truck_license, driver_id, source_address, branch_id, status, total_weight, shift_id)
            VALUES (shift / 2 + 1, day, CASE i % 2 WHEN 0 THEN time '08:40' ELSE time '15:30' END, CASE i % 2 WHEN 0 THEN time '11:05' ELSE time '18:10' END,
                    truck, driver, city, b, 'completed', weight, shift) RETURNING id INTO new_delivery;
            INSERT INTO deliveries.delivery_reports VALUES (new_delivery, city, b, day || 'T07:30:00', driver, truck, '08:40', weight, 'completed', '');
            INSERT INTO deliveries.order_reports (delivery_id, supplier_id, branch_id, order_id, weight, shipment_area_number)
            SELECT new_delivery, supplier, b, new_order, weight, br.shipping_area FROM employees.branches br WHERE br.branch_id = b;
            INSERT INTO operations.activity_log (occurred_at, username, branch_id, module, entity_id, summary) VALUES
                (day + time '11:30', CASE b WHEN 0 THEN 'amir.haddad' ELSE 'shira.golan' END, NULL, 'DELIVERIES', new_delivery, 'Completed delivery ' || new_delivery),
                (day + time '12:10', CASE b WHEN 0 THEN 'yael.mizrahi' ELSE 'gal.ben-ami' END, b, 'ORDERS', new_order, 'Received order ' || new_order);
        END LOOP;
    END LOOP;
END $$;

-- The schedule of next week is half finished -------------------------------------------------------------------------

INSERT INTO employees.shift_requirements (branch_id, week_start, shift_id, role, required_amount)
SELECT s.branch_id, s.week_start, s.shift_id, r.role, r.amount
FROM employees.shifts s CROSS JOIN (VALUES ('ShiftManager', 1), ('Cashier', 2), ('StoreKeeper', 1), ('Driver', 2)) AS r (role, amount)
WHERE s.week_start = pg_temp.week(1)
ON CONFLICT (branch_id, week_start, shift_id, role) DO UPDATE SET required_amount = GREATEST(EXCLUDED.required_amount, employees.shift_requirements.required_amount);
UPDATE employees.shift_requirements SET required_amount = 0 WHERE week_start = pg_temp.week(1) AND role IN ('HrManager', 'DriverManager');

INSERT INTO employees.employee_availability (username, branch_id, week_start, shift_id, role)
SELECT e.username, e.branch_id, pg_temp.week(1), shift_id, r.role
FROM employees.employees e JOIN employees.employee_roles r USING (username) CROSS JOIN generate_series(0, 13) shift_id
WHERE e.fired_date IS NULL AND abs(hashtext(e.username || shift_id)) % 10 < 6
ON CONFLICT DO NOTHING;

-- Monday to Wednesday already have people, the rest of the week is open
INSERT INTO employees.assigned_employees (branch_id, week_start, shift_id, username, role, start_time, end_time)
SELECT branch_id, week_start, shift_id, username, role, start_time, end_time
FROM (SELECT s.branch_id, s.week_start, s.shift_id, s.start_time, s.end_time, v.username, q.role, q.required_amount,
             ROW_NUMBER() OVER (PARTITION BY s.branch_id, s.shift_id, q.role ORDER BY hashtext(v.username || s.shift_id)) AS place,
             (SELECT COUNT(*) FROM employees.assigned_employees a WHERE (a.branch_id, a.week_start, a.shift_id, a.role) = (s.branch_id, s.week_start, s.shift_id, q.role)) AS taken
      FROM employees.shifts s
      JOIN employees.shift_requirements q USING (branch_id, week_start, shift_id)
      JOIN employees.employee_availability v ON v.branch_id = s.branch_id AND v.week_start = s.week_start AND v.shift_id = s.shift_id AND v.role = q.role
      WHERE s.week_start = pg_temp.week(1) AND s.shift_id BETWEEN 0 AND 7 AND v.username NOT IN ('lior.baron', 'admin')
        AND NOT EXISTS (SELECT 1 FROM employees.assigned_employees a WHERE a.username = v.username AND a.week_start = s.week_start AND a.shift_id = s.shift_id)) people
WHERE place + taken <= required_amount;

-- A delivery that is on its way today: one order has arrived, the other one has not --------------------------------------

DO $$
DECLARE
    this_shift integer := EXTRACT(DOW FROM CURRENT_DATE)::integer * 2;
    this_driver text; new_delivery integer;
BEGIN
    SELECT a.username INTO this_driver FROM employees.assigned_employees a JOIN employees.driver_licenses l USING (username)
    WHERE a.branch_id = 0 AND a.week_start = pg_temp.week(0) AND a.shift_id = this_shift AND a.role = 'Driver' AND l.license = 'A' ORDER BY a.username LIMIT 1;
    IF this_driver IS NULL THEN RETURN; END IF;

    INSERT INTO deliveries.deliveries (delivery_day, delivery_date, departure_time, arrival_time, truck_license, driver_id, source_address, branch_id, status, total_weight, shift_id)
    SELECT this_shift / 2 + 1, CURRENT_DATE, time '08:15', NULL, '71-205-38', this_driver, city, 0, 'inProgress', 0, this_shift
    FROM employees.branches WHERE branch_id = 0 RETURNING id INTO new_delivery;
    UPDATE deliveries.delivery_requests SET status = CASE branch_id WHEN 0 THEN 'ARRIVED' ELSE 'SENT' END WHERE (branch_id, order_id) IN ((0, 1), (1, 10));
    INSERT INTO deliveries.order_reports (delivery_id, supplier_id, branch_id, order_id, weight, shipment_area_number)
    SELECT new_delivery, r.supplier_id, r.branch_id, r.order_id, r.total_weight, b.shipping_area
    FROM deliveries.delivery_requests r JOIN employees.branches b USING (branch_id) WHERE (r.branch_id, r.order_id) IN ((0, 1), (1, 10)) ORDER BY r.branch_id;
    UPDATE deliveries.deliveries SET total_weight = (SELECT SUM(weight) FROM deliveries.order_reports WHERE delivery_id = new_delivery) WHERE id = new_delivery;
    INSERT INTO deliveries.delivery_reports SELECT id, source_address, branch_id, CURRENT_DATE || 'T07:30:00', driver_id, truck_license, '08:15', total_weight, status, ''
    FROM deliveries.deliveries WHERE id = new_delivery;
    INSERT INTO deliveries.driver_assignments (branch_id, week_start, shift_num, driver_name, assigned)
    VALUES (0, pg_temp.week(0), this_shift, this_driver, true)
    ON CONFLICT (branch_id, week_start, shift_num, driver_name) DO UPDATE SET assigned = true;
    INSERT INTO deliveries.truck_schedule (license_plate, week_start, shift_number, status, assigned_delivery_id)
    VALUES ('71-205-38', pg_temp.week(0), this_shift, 'Assigned', new_delivery)
    ON CONFLICT (license_plate, week_start, shift_number) DO UPDATE SET status = 'Assigned', assigned_delivery_id = EXCLUDED.assigned_delivery_id;
    INSERT INTO operations.activity_log (occurred_at, username, module, entity_id, summary)
    VALUES (LEAST(now(), CURRENT_DATE + time '08:15'), 'amir.haddad', 'DELIVERIES', new_delivery, 'Delivery ' || new_delivery || ' left');
END $$;

INSERT INTO operations.activity_log (occurred_at, username, branch_id, module, entity_id, summary) VALUES
    (now() - interval '20 hours', 'maya.cohen', 0, 'INVENTORY', '4', 'Added a discount of 20% for Family Shampoo'),
    (now() - interval '26 hours', 'noa.levi', NULL, 'SHIFTS', '0', 'Published the schedule of Be''er Sheva for this week'),
    (now() - interval '2 days', 'daniel.katz', 0, 'SUPPLIERS', '4', 'Agreed on a discount with Galilee Distribution for Sparkling Cola 1L'),
    (now() - interval '3 days', 'noa.levi', NULL, 'EMPLOYEES', 'omer.shapiro', 'Extended the contract of Omer Shapiro');

-- Consistency ------------------------------------------------------------------------------------------------------

-- The baseline assigns a few employees to shifts of a branch they do not work in, which the application never allows
DELETE FROM employees.assigned_employees a USING employees.employees e WHERE e.username = a.username AND e.branch_id <> a.branch_id;
DELETE FROM deliveries.driver_assignments d USING employees.employees e WHERE e.username = d.driver_name AND e.branch_id <> d.branch_id;

-- Staff of the current week and of next week had offered the shifts they work in. A few of next week had not,
-- so that the warning for such an assignment can be seen
INSERT INTO employees.employee_availability (username, branch_id, week_start, shift_id, role)
SELECT username, branch_id, week_start, shift_id, role FROM employees.assigned_employees
WHERE week_start = pg_temp.week(0) OR (week_start = pg_temp.week(1) AND abs(hashtext(username || shift_id)) % 23 <> 0)
ON CONFLICT DO NOTHING;

-- Two contracts end soon, so that the reminder on the employees screen has something to show
UPDATE employees.employees SET end_contract = CURRENT_DATE + 21 WHERE username = 'omer.shapiro';
UPDATE employees.employees SET end_contract = CURRENT_DATE + 58 WHERE username = 'lina.khoury';
