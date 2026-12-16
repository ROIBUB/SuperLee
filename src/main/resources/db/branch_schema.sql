-- The stock tables of a new branch (see BranchProvisioner). BranchSchemaTest compares them with branch_0.
CREATE TABLE ${SCHEMA}.categories (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name character varying(100) NOT NULL,
    type character varying(50) NOT NULL,
    parent_id integer
);

CREATE TABLE ${SCHEMA}.defective_items (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    item_id integer NOT NULL,
    product_id integer NOT NULL,
    defect_type character varying(100) NOT NULL,
    description text NOT NULL,
    defect_date date NOT NULL
);

CREATE TABLE ${SCHEMA}.discounts (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    start_date date NOT NULL,
    end_date date NOT NULL,
    percent integer NOT NULL,
    target_id integer NOT NULL,
    target_type character varying(50) NOT NULL,
    activated boolean DEFAULT false NOT NULL
);

CREATE TABLE ${SCHEMA}.items (
    item_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id integer NOT NULL,
    location character varying(20) NOT NULL,
    buy_price double precision NOT NULL,
    exp_date date NOT NULL
);

CREATE TABLE ${SCHEMA}.periodic_orders (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    supplier_id integer NOT NULL,
    supply_days character varying(100) DEFAULT NULL::character varying,
    last_supplied date,
    has_delivery boolean NOT NULL,
    template_order_id integer
);

CREATE TABLE ${SCHEMA}.periodic_order_lines (
                                                order_id integer NOT NULL,
                                                product_id integer NOT NULL,
                                                product_name character varying(255) NOT NULL,
                                                quantity integer NOT NULL,
                                                unit_price double precision NOT NULL,
                                                PRIMARY KEY (order_id, product_id)
);

CREATE TABLE ${SCHEMA}.price_history (
    product_id integer NOT NULL,
    price double precision NOT NULL,
    start_date date NOT NULL,
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY
);

CREATE TABLE ${SCHEMA}.products (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_name character varying(100) NOT NULL,
    manufacturer character varying(100) NOT NULL,
    main_category character varying(50),
    sub_category character varying(50),
    sub_sub_category character varying(50),
    category_id integer NOT NULL,
    min_quantity integer NOT NULL,
    base_price double precision NOT NULL,
    quantity_in_store integer DEFAULT 0 NOT NULL,
    quantity_in_warehouse integer DEFAULT 0 NOT NULL,
    unit_weight double precision NOT NULL
);

CREATE TABLE ${SCHEMA}.sale_orders (
    order_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_date date NOT NULL,
    total_cost double precision NOT NULL
);

CREATE TABLE ${SCHEMA}.sale_order_lines ( order_id integer NOT NULL,
                                            product_id integer NOT NULL,
                                            product_name character varying(255) NOT NULL,
                                            quantity integer NOT NULL,
                                            unit_price double precision NOT NULL,
                                            PRIMARY KEY (order_id, product_id)
);

CREATE TABLE ${SCHEMA}.suppliers (
    supplier_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    supplier_name character varying(100) NOT NULL,
    has_delivery boolean NOT NULL,
    shipment_area integer NOT NULL
);

CREATE TABLE ${SCHEMA}.supplier_supply_days (supplier_id integer NOT NULL,
                                                day_of_week character varying(10) NOT NULL,
                                             PRIMARY KEY (supplier_id, day_of_week)
);

CREATE TABLE ${SCHEMA}.supply_orders (order_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                         supplier_id integer NOT NULL,
                                         order_date date NOT NULL,
                                         order_status character varying(20) NOT NULL,
                                         arrival_date date,
                                         order_type character varying(20) NOT NULL
);

CREATE TABLE ${SCHEMA}.supply_order_lines (
    order_id integer NOT NULL,
    product_id integer NOT NULL,
    product_name character varying(100) NOT NULL,
    quantity integer NOT NULL,
    unit_price double precision NOT NULL,
    PRIMARY KEY (order_id, product_id)
);

CREATE TABLE ${SCHEMA}.supplier_product_prices (
                                                   supplier_id integer NOT NULL,
                                                   product_id integer NOT NULL,
                                                   base_price double precision NOT NULL,
                                                   PRIMARY KEY (supplier_id, product_id)
);

CREATE TABLE ${SCHEMA}.supplier_product_discount (supplier_id integer NOT NULL,
                                                     product_id integer NOT NULL,
                                                     min_quantity_for_discount integer NOT NULL,
                                                     discount_percent double precision NOT NULL,
                                                     PRIMARY KEY (supplier_id, product_id, min_quantity_for_discount)
);

ALTER TABLE ONLY ${SCHEMA}.categories
    ADD CONSTRAINT fk_category_parent FOREIGN KEY (parent_id) REFERENCES ${SCHEMA}.categories(id);

ALTER TABLE ONLY ${SCHEMA}.defective_items
    ADD CONSTRAINT fk_defective_item FOREIGN KEY (item_id) REFERENCES ${SCHEMA}.items(item_id);

ALTER TABLE ONLY ${SCHEMA}.defective_items
    ADD CONSTRAINT fk_defective_product FOREIGN KEY (product_id) REFERENCES ${SCHEMA}.products(id);

ALTER TABLE ONLY ${SCHEMA}.items
    ADD CONSTRAINT fk_items_product FOREIGN KEY (product_id) REFERENCES ${SCHEMA}.products(id);

ALTER TABLE ONLY ${SCHEMA}.periodic_order_lines
    ADD CONSTRAINT fk_periodic_order FOREIGN KEY (order_id) REFERENCES ${SCHEMA}.periodic_orders(id) ON DELETE CASCADE;

ALTER TABLE ONLY ${SCHEMA}.products
    ADD CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES ${SCHEMA}.categories(id) ON DELETE CASCADE;

ALTER TABLE ONLY ${SCHEMA}.supplier_supply_days
    ADD CONSTRAINT fk_supplier_supply_days FOREIGN KEY (supplier_id) REFERENCES ${SCHEMA}.suppliers(supplier_id);

ALTER TABLE ONLY ${SCHEMA}.supply_order_lines
    ADD CONSTRAINT fk_supply_order FOREIGN KEY (order_id) REFERENCES ${SCHEMA}.supply_orders(order_id);

ALTER TABLE ONLY ${SCHEMA}.periodic_orders
    ADD CONSTRAINT fk_template_order FOREIGN KEY (template_order_id) REFERENCES ${SCHEMA}.supply_orders(order_id);

ALTER TABLE ONLY ${SCHEMA}.price_history
    ADD CONSTRAINT price_history_fk_product FOREIGN KEY (product_id) REFERENCES ${SCHEMA}.products(id);

ALTER TABLE ONLY ${SCHEMA}.sale_order_lines
    ADD CONSTRAINT sale_order_lines_ibfk_1 FOREIGN KEY (order_id) REFERENCES ${SCHEMA}.sale_orders(order_id);

ALTER TABLE ONLY ${SCHEMA}.supplier_product_discount
    ADD CONSTRAINT supplier_product_discount_fk_product FOREIGN KEY (product_id) REFERENCES ${SCHEMA}.products(id);

ALTER TABLE ONLY ${SCHEMA}.supplier_product_discount
    ADD CONSTRAINT supplier_product_discount_fk_supplier FOREIGN KEY (supplier_id) REFERENCES ${SCHEMA}.suppliers(supplier_id);

ALTER TABLE ONLY ${SCHEMA}.supplier_product_prices
    ADD CONSTRAINT supplier_product_prices_fk_product FOREIGN KEY (product_id) REFERENCES ${SCHEMA}.products(id);

ALTER TABLE ONLY ${SCHEMA}.supplier_product_prices
    ADD CONSTRAINT supplier_product_prices_fk_supplier FOREIGN KEY (supplier_id) REFERENCES ${SCHEMA}.suppliers(supplier_id);

CREATE INDEX price_history_product_idx ON ${SCHEMA}.price_history (product_id, start_date, id);
CREATE INDEX items_product_idx ON ${SCHEMA}.items (product_id);
