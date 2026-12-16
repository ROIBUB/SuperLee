package DataLayer.query;

import DomainLayer.BusinessException;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

import static DataLayer.query.QueryRunner.params;
import static DataLayer.query.QueryRunner.pattern;

/** Products, stock, sales and discounts of the current branch. */
@Repository
public class ProductQueries {
    private static final String PRODUCTS = """
            SELECT p.id, p.product_name AS name, p.manufacturer, c1.name AS category, c2.name AS sub_category, c3.name AS product_type,
                   p.category_id, p.base_price,
                   COALESCE((SELECT h.price FROM price_history h WHERE h.product_id = p.id AND h.start_date <= CURRENT_DATE
                             ORDER BY h.start_date DESC, h.id DESC LIMIT 1), p.base_price) AS current_price,
                   p.min_quantity, p.quantity_in_store AS in_store, p.quantity_in_warehouse AS in_warehouse,
                   p.quantity_in_store + p.quantity_in_warehouse AS total, p.unit_weight,
                   CASE WHEN p.quantity_in_store + p.quantity_in_warehouse = 0 THEN 'OUT_OF_STOCK'
                        WHEN p.quantity_in_store + p.quantity_in_warehouse <= p.min_quantity THEN 'LOW' ELSE 'OK' END AS status
            FROM products p
            LEFT JOIN categories c3 ON c3.id = p.category_id
            LEFT JOIN categories c2 ON c2.id = c3.parent_id
            LEFT JOIN categories c1 ON c1.id = c2.parent_id
            """;

    private final QueryRunner queries;

    public ProductQueries(QueryRunner queries) {
        this.queries = queries;
    }

    public record ProductRow(int id, String name, String manufacturer, String category, String subCategory, String productType,
                             int categoryId, double basePrice, double currentPrice, int minQuantity, int inStore, int inWarehouse,
                             int total, double unitWeight, String status) {}

    /** Units of a product that lie in the same place and expire on the same day. */
    public record Batch(String location, LocalDate expiryDate, int quantity) {}

    public record PricePoint(LocalDate startDate, double price) {}

    public record Offer(int supplierId, String supplierName, double price, String discounts) {}

    public record DiscountRow(int id, String targetType, int targetId, String targetName, int percent, LocalDate startDate, LocalDate endDate, String status) {}

    public record ProductDetails(ProductRow product, List<Batch> batches, List<PricePoint> priceHistory, List<Offer> offers, List<DiscountRow> discounts) {}

    public Page<ProductRow> findProducts(String search, Integer categoryId, String status, PageRequest page) {
        return queries.page("SELECT * FROM (" + PRODUCTS + """
                WHERE (CAST(:search AS text) IS NULL OR p.product_name ILIKE :search OR p.manufacturer ILIKE :search)
                  AND (CAST(:category AS integer) IS NULL OR :category IN (c1.id, c2.id, c3.id))) list
                WHERE CAST(:status AS text) IS NULL OR status = :status OR (:status = 'BELOW_MINIMUM' AND status <> 'OK')""",
                params("search", pattern(search), "category", categoryId, "status", status), page, "name", ProductRow.class);
    }

    public ProductRow findProduct(int id) {
        return queries.list(PRODUCTS + "WHERE p.id = :id", params("id", id), ProductRow.class).stream().findFirst()
                .orElseThrow(() -> BusinessException.notFound("Product " + id + " does not exist"));
    }

    public List<Batch> findBatches(int productId) {
        return queries.list("""
                SELECT location, exp_date AS expiry_date, COUNT(*) AS quantity FROM items
                WHERE product_id = :id GROUP BY location, exp_date ORDER BY exp_date, location""", params("id", productId), Batch.class);
    }

    /** The items of one batch that should be used first. */
    public List<Integer> findItems(int productId, String location, LocalDate expiryDate, int limit) {
        return queries.list("""
                SELECT item_id FROM items WHERE product_id = :id AND location = :location
                  AND (CAST(:expiry AS date) IS NULL OR exp_date = :expiry) ORDER BY exp_date, item_id LIMIT :limit""",
                params("id", productId, "location", location, "expiry", expiryDate, "limit", limit), Integer.class);
    }

    /** Includes the offers of suppliers, which only some roles may see. */
    public ProductDetails findDetails(int id, boolean withOffers) {
        ProductRow product = findProduct(id);
        List<PricePoint> prices = queries.list("SELECT start_date, price FROM price_history WHERE product_id = :id ORDER BY start_date, id",
                params("id", id), PricePoint.class);
        List<Offer> offers = withOffers ? queries.list("""
                SELECT s.supplier_id, s.supplier_name, pp.base_price AS price,
                       (SELECT string_agg(d.min_quantity_for_discount || '+ units: ' || d.discount_percent || '%', ', ' ORDER BY d.min_quantity_for_discount)
                        FROM supplier_product_discount d WHERE d.supplier_id = s.supplier_id AND d.product_id = pp.product_id) AS discounts
                FROM supplier_product_prices pp JOIN suppliers s USING (supplier_id)
                WHERE pp.product_id = :id ORDER BY pp.base_price""", params("id", id), Offer.class) : List.of();
        List<DiscountRow> discounts = queries.list("SELECT * FROM (" + DISCOUNTS + """
                ) d WHERE status <> 'EXPIRED' AND ((target_type = 'PRODUCT' AND target_id = :id) OR (target_type = 'CATEGORY' AND target_id IN (
                    SELECT unnest(ARRAY[c3.id, c2.id, c2.parent_id]) FROM products p JOIN categories c3 ON c3.id = p.category_id
                    LEFT JOIN categories c2 ON c2.id = c3.parent_id WHERE p.id = :id))) ORDER BY start_date""", params("id", id), DiscountRow.class);
        return new ProductDetails(product, findBatches(id), prices, offers, discounts);
    }

    private static final String DISCOUNTS = """
            SELECT d.id, d.target_type, d.target_id, COALESCE(p.product_name, c.name) AS target_name, d.percent, d.start_date, d.end_date,
                   CASE WHEN d.end_date < CURRENT_DATE THEN 'EXPIRED' WHEN d.start_date > CURRENT_DATE THEN 'UPCOMING' ELSE 'ACTIVE' END AS status
            FROM discounts d
            LEFT JOIN products p ON d.target_type = 'PRODUCT' AND p.id = d.target_id
            LEFT JOIN categories c ON d.target_type = 'CATEGORY' AND c.id = d.target_id""";

    public List<DiscountRow> findDiscounts() {
        return queries.list(DISCOUNTS + " ORDER BY d.start_date DESC, d.id", params(), DiscountRow.class);
    }

    public record CategoryRow(int id, String name, String type, Integer parentId, int products, int lowStock) {}

    /** Every category with the number of products below it. */
    public List<CategoryRow> findCategories() {
        return queries.list("""
                WITH leaf AS (
                    SELECT c3.id AS c3, c2.id AS c2, c2.parent_id AS c1, p.quantity_in_store + p.quantity_in_warehouse <= p.min_quantity AS low
                    FROM products p JOIN categories c3 ON c3.id = p.category_id LEFT JOIN categories c2 ON c2.id = c3.parent_id)
                SELECT c.id, c.name, c.type, c.parent_id, COUNT(leaf.c3) AS products, COUNT(*) FILTER (WHERE leaf.low) AS low_stock
                FROM categories c LEFT JOIN leaf ON c.id IN (leaf.c1, leaf.c2, leaf.c3)
                GROUP BY c.id ORDER BY c.name""", params(), CategoryRow.class);
    }

    public record ShortageRow(int id, String name, String manufacturer, int total, int minQuantity, int missing, Integer pendingOrderId, boolean hasSupplier) {}

    /** Products that reached their minimum. An order that is on its way is shown next to them. */
    public List<ShortageRow> findShortages() {
        return queries.list("""
                SELECT p.id, p.product_name AS name, p.manufacturer, p.quantity_in_store + p.quantity_in_warehouse AS total, p.min_quantity,
                       p.min_quantity - p.quantity_in_store - p.quantity_in_warehouse AS missing,
                       (SELECT MAX(o.order_id) FROM supply_orders o JOIN supply_order_lines l USING (order_id)
                        WHERE l.product_id = p.id AND o.order_status = 'Ordered') AS pending_order_id,
                       EXISTS (SELECT 1 FROM supplier_product_prices s WHERE s.product_id = p.id) AS has_supplier
                FROM products p WHERE p.quantity_in_store + p.quantity_in_warehouse <= p.min_quantity
                ORDER BY missing DESC, p.product_name""", params(), ShortageRow.class);
    }

    public record DefectRow(int id, int productId, String productName, String defectType, String description, LocalDate defectDate) {}

    public Page<DefectRow> findDefects(LocalDate from, LocalDate to, PageRequest page) {
        return queries.page("""
                SELECT d.id, d.product_id, p.product_name, d.defect_type, d.description, d.defect_date
                FROM defective_items d LEFT JOIN products p ON p.id = d.product_id
                WHERE (CAST(:from AS date) IS NULL OR d.defect_date >= :from) AND (CAST(:to AS date) IS NULL OR d.defect_date <= :to)""",
                params("from", from, "to", to), page, "defectDate,desc", DefectRow.class);
    }

    public record SaleRow(int id, LocalDate saleDate, int units, double revenue, double cost) {}

    public record SaleLine(int productId, String productName, int quantity, double unitPrice) {}

    public record SaleDetails(SaleRow sale, List<SaleLine> lines) {}

    private static final String SALES = """
            SELECT o.order_id AS id, o.order_date AS sale_date, COALESCE(SUM(l.quantity), 0) AS units,
                   COALESCE(SUM(l.quantity * l.unit_price), 0) AS revenue, o.total_cost AS cost
            FROM sale_orders o LEFT JOIN sale_order_lines l USING (order_id)
            WHERE (CAST(:id AS integer) IS NULL OR o.order_id = :id)
              AND (CAST(:from AS date) IS NULL OR o.order_date >= :from) AND (CAST(:to AS date) IS NULL OR o.order_date <= :to)
            GROUP BY o.order_id""";

    public Page<SaleRow> findSales(LocalDate from, LocalDate to, PageRequest page) {
        return queries.page(SALES, params("id", null, "from", from, "to", to), page, "id,desc", SaleRow.class);
    }

    public SaleDetails findSale(int id) {
        SaleRow sale = queries.list(SALES, params("id", id, "from", null, "to", null), SaleRow.class).stream().findFirst()
                .orElseThrow(() -> BusinessException.notFound("Sale " + id + " does not exist"));
        return new SaleDetails(sale, queries.list("SELECT product_id, product_name, quantity, unit_price FROM sale_order_lines WHERE order_id = :id ORDER BY product_id",
                params("id", id), SaleLine.class));
    }

    public record ProductSales(int productId, String productName, int units, double revenue) {}

    /** All products with the units sold in the last days, best sellers first. Unsold products have zero units. */
    public List<ProductSales> findSalesByProduct(int days) {
        return queries.list("""
                SELECT p.id AS product_id, p.product_name, COALESCE(SUM(l.quantity), 0) AS units, COALESCE(SUM(l.quantity * l.unit_price), 0) AS revenue
                FROM products p LEFT JOIN (sale_order_lines l JOIN sale_orders o ON o.order_id = l.order_id AND o.order_date > CURRENT_DATE - :days) ON l.product_id = p.id
                GROUP BY p.id ORDER BY units DESC, p.product_name""", params("days", days), ProductSales.class);
    }
}
