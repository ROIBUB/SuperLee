--
-- PostgreSQL database dump
--

-- Dumped from database version 17.5
-- Dumped by pg_dump version 17.5

-- Started on 2025-06-16 16:55:35

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- TOC entry 7 (class 2615 OID 17064)
-- Name: empty_branch; Type: SCHEMA; Schema: -; Owner: postgres
--




SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- TOC entry 246 (class 1259 OID 17065)
-- Name: categories; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.categories (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name character varying(100) NOT NULL,
    type character varying(50) NOT NULL,
    parent_id integer
);


ALTER TABLE ${SCHEMA}.categories OWNER TO postgres;

--
-- TOC entry 260 (class 1259 OID 17163)
-- Name: defective_items; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.defective_items (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    item_id integer NOT NULL,
    product_id integer NOT NULL,
    defect_type character varying(100) NOT NULL,
    description text NOT NULL,
    defect_date date NOT NULL
);


ALTER TABLE ${SCHEMA}.defective_items OWNER TO postgres;

--
-- TOC entry 259 (class 1259 OID 17162)
-- Name: defective_items_id_seq; Type: SEQUENCE; Schema: empty_branch; Owner: postgres
--



--
-- TOC entry 258 (class 1259 OID 17156)
-- Name: discounts; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.discounts (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    start_date date NOT NULL,
    end_date date NOT NULL,
    percent integer NOT NULL,
    target_id integer NOT NULL,
    target_type character varying(50) NOT NULL,
    activated boolean DEFAULT false NOT NULL
);


ALTER TABLE ${SCHEMA}.discounts OWNER TO postgres;

--
-- TOC entry 257 (class 1259 OID 17155)
-- Name: discounts_id_seq; Type: SEQUENCE; Schema: empty_branch; Owner: postgres
--



--
-- TOC entry 250 (class 1259 OID 17089)
-- Name: items; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.items (
    item_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id integer NOT NULL,
    location character varying(20) NOT NULL,
    buy_price double precision NOT NULL,
    exp_date date NOT NULL
);


ALTER TABLE ${SCHEMA}.items OWNER TO postgres;


--
-- TOC entry 265 (class 1259 OID 17197)
-- Name: periodic_orders; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.periodic_orders (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    supplier_id integer NOT NULL,
    supply_days character varying(100) DEFAULT NULL::character varying,
    last_supplied date,
    has_delivery boolean NOT NULL,
    template_order_id integer
);


ALTER TABLE ${SCHEMA}.periodic_orders OWNER TO postgres;



--
-- TOC entry 266 (class 1259 OID 17208)
-- Name: periodic_order_lines; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.periodic_order_lines (
                                                order_id integer NOT NULL,
                                                product_id integer NOT NULL,
                                                product_name character varying(255) NOT NULL,
                                                quantity integer NOT NULL,
                                                unit_price double precision NOT NULL,
                                                PRIMARY KEY (order_id, product_id)
);


ALTER TABLE ${SCHEMA}.periodic_order_lines OWNER TO postgres;


--
-- TOC entry 256 (class 1259 OID 17145)
-- Name: price_history; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.price_history (
    product_id integer NOT NULL,
    price double precision NOT NULL,
    start_date date NOT NULL,
    PRIMARY KEY (product_id, price, start_date)
);


ALTER TABLE ${SCHEMA}.price_history OWNER TO postgres;

--
-- TOC entry 248 (class 1259 OID 17076)
-- Name: products; Type: TABLE; Schema: empty_branch; Owner: postgres
--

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


ALTER TABLE ${SCHEMA}.products OWNER TO postgres;

--
-- TOC entry 247 (class 1259 OID 17075)
-- Name: products_id_seq; Type: SEQUENCE; Schema: empty_branch; Owner: postgres
--


--
-- TOC entry 268 (class 1259 OID 17219)
-- Name: sale_orders; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.sale_orders (
    order_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_date date NOT NULL,
    total_cost double precision NOT NULL
);


ALTER TABLE ${SCHEMA}.sale_orders OWNER TO postgres;


--
-- TOC entry 269 (class 1259 OID 17224)
-- Name: sale_order_lines; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.sale_order_lines ( order_id integer NOT NULL,
                                            product_id integer NOT NULL,
                                            product_name character varying(255) NOT NULL,
                                            quantity integer NOT NULL,
                                            unit_price double precision NOT NULL,
                                            PRIMARY KEY (order_id, product_id)
);


ALTER TABLE ${SCHEMA}.sale_order_lines OWNER TO postgres;



--
-- TOC entry 252 (class 1259 OID 17100)
-- Name: suppliers; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.suppliers (
    supplier_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    supplier_name character varying(100) NOT NULL,
    has_delivery boolean NOT NULL,
    shipment_area integer NOT NULL
);


ALTER TABLE ${SCHEMA}.suppliers OWNER TO postgres;

-- TOC entry 253 (class 1259 OID 17105)
-- Name: supplier_supply_days; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.supplier_supply_days (supplier_id integer NOT NULL,
                                                day_of_week character varying(10) NOT NULL,
                                             PRIMARY KEY (supplier_id, day_of_week)
);


ALTER TABLE ${SCHEMA}.supplier_supply_days OWNER TO postgres;

--
-- TOC entry 262 (class 1259 OID 17181)
-- Name: supply_orders; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.supply_orders (order_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                         supplier_id integer NOT NULL,
                                         order_date date NOT NULL,
                                         order_status character varying(20) NOT NULL,
                                         arrival_date date,
                                         order_type character varying(20) NOT NULL
);


ALTER TABLE ${SCHEMA}.supply_orders OWNER TO postgres;


--
-- TOC entry 263 (class 1259 OID 17186)
-- Name: supply_order_lines; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.supply_order_lines (
    order_id integer NOT NULL,
    product_id integer NOT NULL,
    product_name character varying(100) NOT NULL,
    quantity integer NOT NULL,
    unit_price double precision NOT NULL,
    PRIMARY KEY (order_id, product_id)
);


ALTER TABLE ${SCHEMA}.supply_order_lines OWNER TO postgres;

--
-- TOC entry 254 (class 1259 OID 17115)
-- Name: supplier_product_prices; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.supplier_product_prices (
                                                   supplier_id integer NOT NULL,
                                                   product_id integer NOT NULL,
                                                   base_price double precision NOT NULL,
                                                   PRIMARY KEY (supplier_id, product_id)
);


ALTER TABLE ${SCHEMA}.supplier_product_prices OWNER TO postgres;

--

--
-- TOC entry 255 (class 1259 OID 17130)
-- Name: supplier_product_discount; Type: TABLE; Schema: empty_branch; Owner: postgres
--

CREATE TABLE ${SCHEMA}.supplier_product_discount (supplier_id integer NOT NULL,
                                                     product_id integer NOT NULL,
                                                     min_quantity_for_discount integer NOT NULL,
                                                     discount_percent double precision NOT NULL,
                                                     PRIMARY KEY (supplier_id, product_id, min_quantity_for_discount)
);


ALTER TABLE ${SCHEMA}.supplier_product_discount OWNER TO postgres;



--
-- TOC entry 4967 (class 2606 OID 17070)
-- Name: categories fk_category_parent; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.categories
    ADD CONSTRAINT fk_category_parent FOREIGN KEY (parent_id) REFERENCES ${SCHEMA}.categories(id);


--
-- TOC entry 4976 (class 2606 OID 17175)
-- Name: defective_items fk_defective_item; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.defective_items
    ADD CONSTRAINT fk_defective_item FOREIGN KEY (item_id) REFERENCES ${SCHEMA}.items(item_id);


--
-- TOC entry 4977 (class 2606 OID 17170)
-- Name: defective_items fk_defective_product; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.defective_items
    ADD CONSTRAINT fk_defective_product FOREIGN KEY (product_id) REFERENCES ${SCHEMA}.products(id);


--
-- TOC entry 4969 (class 2606 OID 17094)
-- Name: items fk_items_product; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.items
    ADD CONSTRAINT fk_items_product FOREIGN KEY (product_id) REFERENCES ${SCHEMA}.products(id);


--
-- TOC entry 4980 (class 2606 OID 17213)
-- Name: periodic_order_lines fk_periodic_order; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.periodic_order_lines
    ADD CONSTRAINT fk_periodic_order FOREIGN KEY (order_id) REFERENCES ${SCHEMA}.periodic_orders(id) ON DELETE CASCADE;


--
-- TOC entry 4968 (class 2606 OID 17083)
-- Name: products fk_products_category; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.products
    ADD CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES ${SCHEMA}.categories(id) ON DELETE CASCADE;


--
-- TOC entry 4970 (class 2606 OID 17110)
-- Name: supplier_supply_days fk_supplier_supply_days; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.supplier_supply_days
    ADD CONSTRAINT fk_supplier_supply_days FOREIGN KEY (supplier_id) REFERENCES ${SCHEMA}.suppliers(supplier_id);


--
-- TOC entry 4978 (class 2606 OID 17191)
-- Name: supply_order_lines fk_supply_order; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.supply_order_lines
    ADD CONSTRAINT fk_supply_order FOREIGN KEY (order_id) REFERENCES ${SCHEMA}.supply_orders(order_id);


--
-- TOC entry 4979 (class 2606 OID 17203)
-- Name: periodic_orders fk_template_order; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.periodic_orders
    ADD CONSTRAINT fk_template_order FOREIGN KEY (template_order_id) REFERENCES ${SCHEMA}.supply_orders(order_id);


--
-- TOC entry 4975 (class 2606 OID 17150)
-- Name: price_history price_history_fk_product; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.price_history
    ADD CONSTRAINT price_history_fk_product FOREIGN KEY (product_id) REFERENCES ${SCHEMA}.products(id);


--
-- TOC entry 4981 (class 2606 OID 17229)
-- Name: sale_order_lines sale_order_lines_ibfk_1; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.sale_order_lines
    ADD CONSTRAINT sale_order_lines_ibfk_1 FOREIGN KEY (order_id) REFERENCES ${SCHEMA}.sale_orders(order_id);


--
-- TOC entry 4973 (class 2606 OID 17140)
-- Name: supplier_product_discount supplier_product_discount_fk_product; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.supplier_product_discount
    ADD CONSTRAINT supplier_product_discount_fk_product FOREIGN KEY (product_id) REFERENCES ${SCHEMA}.products(id);


--
-- TOC entry 4974 (class 2606 OID 17135)
-- Name: supplier_product_discount supplier_product_discount_fk_supplier; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.supplier_product_discount
    ADD CONSTRAINT supplier_product_discount_fk_supplier FOREIGN KEY (supplier_id) REFERENCES ${SCHEMA}.suppliers(supplier_id);


--
-- TOC entry 4971 (class 2606 OID 17125)
-- Name: supplier_product_prices supplier_product_prices_fk_product; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.supplier_product_prices
    ADD CONSTRAINT supplier_product_prices_fk_product FOREIGN KEY (product_id) REFERENCES ${SCHEMA}.products(id);


--
-- TOC entry 4972 (class 2606 OID 17120)
-- Name: supplier_product_prices supplier_product_prices_fk_supplier; Type: FK CONSTRAINT; Schema: empty_branch; Owner: postgres
--

ALTER TABLE ONLY ${SCHEMA}.supplier_product_prices
    ADD CONSTRAINT supplier_product_prices_fk_supplier FOREIGN KEY (supplier_id) REFERENCES ${SCHEMA}.suppliers(supplier_id);


-- Completed on 2025-06-16 16:55:36

--
-- PostgreSQL database dump complete
--

