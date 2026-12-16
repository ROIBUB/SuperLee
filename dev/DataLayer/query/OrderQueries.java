package DataLayer.query;

import DataLayer.BranchContext;
import DomainLayer.BusinessException;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

import static DataLayer.query.QueryRunner.params;
import static DataLayer.query.QueryRunner.pattern;

/** Supply orders, periodic orders and suppliers of the current branch. */
@Repository
public class OrderQueries {
    /** The stage joins the state of the order with the state of its transport request. */
    private static final String ORDERS = """
            SELECT * FROM (
                SELECT o.order_id AS id, o.supplier_id, s.supplier_name, o.order_type AS type, o.order_date, r.order_date AS supply_date,
                       o.arrival_date AS received_date, rep.delivery_id, r.total_weight AS weight,
                       (SELECT COUNT(*) FROM supply_order_lines l WHERE l.order_id = o.order_id) AS line_count,
                       (SELECT COALESCE(SUM(l.quantity), 0) FROM supply_order_lines l WHERE l.order_id = o.order_id) AS units,
                       (SELECT COALESCE(SUM(l.quantity * l.unit_price), 0) FROM supply_order_lines l WHERE l.order_id = o.order_id) AS total_price,
                       CASE WHEN o.order_status = 'Received' THEN 'RECEIVED' WHEN r.status = 'ARRIVED' THEN 'READY_TO_RECEIVE'
                            WHEN r.status = 'SENT' THEN 'IN_TRANSIT' WHEN r.status = 'ASSIGNED' THEN 'PLANNED'
                            WHEN r.status = 'WAIT' THEN 'AWAITING_DELIVERY' ELSE 'OPEN' END AS stage
                FROM supply_orders o
                LEFT JOIN suppliers s USING (supplier_id)
                LEFT JOIN deliveries.delivery_requests r ON r.branch_id = :branch AND r.order_id = o.order_id
                LEFT JOIN deliveries.order_reports rep ON rep.branch_id = :branch AND rep.order_id = o.order_id
                WHERE o.order_type <> 'TEMPLATE') orders
            """;

    private final QueryRunner queries;

    public OrderQueries(QueryRunner queries) {
        this.queries = queries;
    }

    public record OrderRow(int id, int supplierId, String supplierName, String type, LocalDate orderDate, LocalDate supplyDate, LocalDate receivedDate,
                           Integer deliveryId, Double weight, int lineCount, int units, double totalPrice, String stage) {}

    public record OrderLineRow(int productId, String productName, int quantity, double unitPrice) {}

    public record OrderDetails(OrderRow order, List<OrderLineRow> lines) {}

    public Page<OrderRow> findOrders(String search, String stage, String type, Integer supplierId, PageRequest page) {
        return queries.page(ORDERS + """
                WHERE (CAST(:search AS text) IS NULL OR supplier_name ILIKE :search OR CAST(id AS text) ILIKE :search)
                  AND (CAST(:stage AS text) IS NULL OR stage = :stage OR (:stage = 'OPEN_ORDERS' AND stage <> 'RECEIVED'))
                  AND (CAST(:type AS text) IS NULL OR type = :type) AND (CAST(:supplier AS integer) IS NULL OR supplier_id = :supplier)""",
                params("branch", BranchContext.get(), "search", pattern(search), "stage", stage, "type", type, "supplier", supplierId),
                page, "id,desc", OrderRow.class);
    }

    public OrderDetails findOrder(int id) {
        OrderRow order = queries.list(ORDERS + "WHERE id = :id", params("branch", BranchContext.get(), "id", id), OrderRow.class).stream().findFirst()
                .orElseThrow(() -> BusinessException.notFound("Order " + id + " does not exist"));
        return new OrderDetails(order, queries.list("SELECT product_id, product_name, quantity, unit_price FROM supply_order_lines WHERE order_id = :id ORDER BY product_id",
                params("id", id), OrderLineRow.class));
    }

    public record PeriodicRow(int id, int supplierId, String supplierName, String supplyDays, LocalDate lastOrdered, boolean editable,
                              int lineCount, int units, double totalPrice) {}

    public record PeriodicDetails(PeriodicRow order, List<OrderLineRow> lines) {}

    private static final String PERIODIC = """
            SELECT p.id, p.supplier_id, s.supplier_name, p.supply_days, p.last_supplied AS last_ordered, t.order_status = 'Open' AS editable,
                   COUNT(l.product_id) AS line_count, COALESCE(SUM(l.quantity), 0) AS units, COALESCE(SUM(l.quantity * l.unit_price), 0) AS total_price
            FROM periodic_orders p JOIN supply_orders t ON t.order_id = p.template_order_id LEFT JOIN suppliers s ON s.supplier_id = p.supplier_id
            LEFT JOIN periodic_order_lines l ON l.order_id = p.id
            WHERE CAST(:id AS integer) IS NULL OR p.id = :id
            GROUP BY p.id, s.supplier_name, t.order_status ORDER BY p.id""";

    public List<PeriodicRow> findPeriodicOrders() {
        return queries.list(PERIODIC, params("id", null), PeriodicRow.class);
    }

    public PeriodicDetails findPeriodicOrder(int id) {
        PeriodicRow order = queries.list(PERIODIC, params("id", id), PeriodicRow.class).stream().findFirst()
                .orElseThrow(() -> BusinessException.notFound("Periodic order " + id + " does not exist"));
        return new PeriodicDetails(order, queries.list("SELECT product_id, product_name, quantity, unit_price FROM periodic_order_lines WHERE order_id = :id ORDER BY product_id",
                params("id", id), OrderLineRow.class));
    }

    public record SupplierRow(int id, String name, boolean hasDelivery, int shipmentArea, String supplyDays, int products, int openOrders) {}

    public record CatalogRow(int productId, String productName, double price) {}

    public record AgreementRow(int productId, String productName, int minQuantity, double discountPercent) {}

    public record SupplierDetails(SupplierRow supplier, List<CatalogRow> catalog, List<AgreementRow> agreements) {}

    private static final String SUPPLIERS = """
            SELECT s.supplier_id AS id, s.supplier_name AS name, s.has_delivery, s.shipment_area,
                   (SELECT string_agg(d.day_of_week, ',') FROM supplier_supply_days d WHERE d.supplier_id = s.supplier_id) AS supply_days,
                   (SELECT COUNT(*) FROM supplier_product_prices p WHERE p.supplier_id = s.supplier_id) AS products,
                   (SELECT COUNT(*) FROM supply_orders o WHERE o.supplier_id = s.supplier_id AND o.order_status = 'Ordered') AS open_orders
            FROM suppliers s
            """;

    public Page<SupplierRow> findSuppliers(String search, PageRequest page) {
        return queries.page(SUPPLIERS + "WHERE CAST(:search AS text) IS NULL OR s.supplier_name ILIKE :search", params("search", pattern(search)), page, "name", SupplierRow.class);
    }

    public SupplierDetails findSupplier(int id) {
        SupplierRow supplier = queries.list(SUPPLIERS + "WHERE s.supplier_id = :id", params("id", id), SupplierRow.class).stream().findFirst()
                .orElseThrow(() -> BusinessException.notFound("Supplier " + id + " does not exist"));
        return new SupplierDetails(supplier,
                queries.list("""
                        SELECT pp.product_id, p.product_name, pp.base_price AS price FROM supplier_product_prices pp JOIN products p ON p.id = pp.product_id
                        WHERE pp.supplier_id = :id ORDER BY p.product_name""", params("id", id), CatalogRow.class),
                queries.list("""
                        SELECT d.product_id, p.product_name, d.min_quantity_for_discount AS min_quantity, d.discount_percent
                        FROM supplier_product_discount d JOIN products p ON p.id = d.product_id
                        WHERE d.supplier_id = :id ORDER BY p.product_name, d.min_quantity_for_discount""", params("id", id), AgreementRow.class));
    }
}
