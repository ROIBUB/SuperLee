package ServiceLayer;

import DataLayer.query.ProductQueries;
import DataLayer.query.ProductQueries.ProductRow;
import DomainLayer.BusinessException;
import DomainLayer.inventoryDomain.discount.DiscountTargetType;
import DomainLayer.inventoryDomain.manager.DiscountManager;
import DomainLayer.inventoryDomain.manager.InventoryManager;
import DomainLayer.inventoryDomain.manager.SalesManager;
import ServiceLayer.ActivityLog.Module;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Changes to the stock of the current branch, made through the API. */
@Service
@Transactional(rollbackFor = Exception.class)
public class StockOperations {
    private final InventoryManager inventory;
    private final SalesManager sales;
    private final DiscountManager discounts;
    private final ProductQueries queries;
    private final JdbcClient jdbc;
    private final ActivityLog activity;

    public StockOperations(InventoryManager inventory, SalesManager sales, DiscountManager discounts, ProductQueries queries, JdbcClient jdbc, ActivityLog activity) {
        this.inventory = inventory;
        this.sales = sales;
        this.discounts = discounts;
        this.queries = queries;
        this.jdbc = jdbc;
        this.activity = activity;
    }

    public record NewProduct(String name, String manufacturer, String category, String subCategory, String productType,
                             int minQuantity, double price, double unitWeight) {}

    public int createProduct(NewProduct p) {
        if (jdbc.sql("SELECT EXISTS (SELECT 1 FROM products WHERE lower(product_name) = lower(?) AND lower(manufacturer) = lower(?))")
                .params(p.name(), p.manufacturer()).query(Boolean.class).single()) {
            throw BusinessException.conflict(p.name() + " of " + p.manufacturer() + " already exists");
        }
        int id = inventory.creatAndAddNewProduct(p.name(), p.manufacturer(), p.category(), p.minQuantity(), p.price(), p.subCategory(), p.productType(), p.unitWeight());
        activity.log(Module.INVENTORY, id, "Added the product " + p.name());
        return id;
    }

    public void changePrice(int productId, double price) {
        ProductRow product = queries.findProduct(productId);
        if (!inventory.updateProductPrice(productId, price)) {
            throw BusinessException.conflict("The product already has this price");
        }
        activity.log(Module.INVENTORY, productId, "Changed the price of %s from %.2f to %.2f".formatted(product.name(), product.basePrice(), price));
    }

    public void setMinimum(int productId, int minimum) {
        ProductRow product = queries.findProduct(productId);
        inventory.setProductReorderThreshold(productId, minimum);
        activity.log(Module.INVENTORY, productId, "Set the minimum of " + product.name() + " to " + minimum);
    }

    /** Average daily sales of the last month plus a reserve. */
    public int calculateMinimum(int productId, int reserve) {
        queries.findProduct(productId);
        inventory.autoAdjustMinQuantity(productId, reserve);
        ProductRow product = queries.findProduct(productId);
        activity.log(Module.INVENTORY, productId, "Calculated the minimum of " + product.name() + ": " + product.minQuantity());
        return product.minQuantity();
    }

    public void deleteProduct(int productId) {
        ProductRow product = queries.findProduct(productId);
        if (jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM supply_orders o JOIN supply_order_lines l USING (order_id) WHERE l.product_id = :id AND o.order_status = 'Ordered')
                    OR EXISTS (SELECT 1 FROM periodic_order_lines WHERE product_id = :id)""").param("id", productId).query(Boolean.class).single()) {
            throw BusinessException.conflict(product.name() + " is part of an open order and cannot be deleted");
        }
        if (!inventory.canDeleteProduct(productId)) {
            throw BusinessException.conflict("Only a product without stock can be deleted");
        }
        activity.log(Module.INVENTORY, productId, "Deleted the product " + product.name());
    }

    /** Moves units from the warehouse to the shelves, those that expire first. */
    public void moveToStore(int productId, int quantity) {
        ProductRow product = queries.findProduct(productId);
        List<Integer> items = queries.findItems(productId, "WAREHOUSE", null, quantity);
        if (items.size() < quantity) {
            throw BusinessException.conflict("Only " + items.size() + " units of " + product.name() + " are in the warehouse");
        }
        for (int item : items) {
            requireUnchanged(inventory.moveItemToStore(item));
        }
        activity.log(Module.INVENTORY, productId, "Moved " + quantity + " units of " + product.name() + " to the store");
    }

    public void reportDefects(int productId, String location, LocalDate expiryDate, int quantity, String type, String description) {
        ProductRow product = queries.findProduct(productId);
        List<Integer> items = queries.findItems(productId, location, expiryDate, quantity);
        if (items.size() < quantity) {
            throw BusinessException.conflict("There are only " + items.size() + " such units of " + product.name());
        }
        for (int item : items) {
            requireUnchanged(inventory.reportDefectiveItem(productId, item, type, description));
        }
        activity.log(Module.INVENTORY, productId, "Reported " + quantity + " defective units of " + product.name());
    }

    private static void requireUnchanged(boolean success) {
        if (!success) {
            throw BusinessException.conflict("The stock was changed at the same time. Please try again");
        }
    }

    public int sell(Map<Integer, Integer> quantityByProduct) {
        int id = sales.sell(quantityByProduct);
        activity.log(Module.INVENTORY, id, "Completed sale " + id + " with " + quantityByProduct.values().stream().mapToInt(q -> q).sum() + " units");
        return id;
    }

    public void createDiscount(DiscountTargetType type, int targetId, int percent, LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw BusinessException.rule("The discount must end after it starts");
        }
        if (end.isBefore(LocalDate.now())) {
            throw BusinessException.rule("The discount is already over");
        }
        if (!discounts.existTarget(targetId, type)) {
            throw BusinessException.notFound("The product or category does not exist");
        }
        if (discounts.hasOverlappingDiscount(start, end, targetId, type)) {
            throw BusinessException.conflict("Another discount is planned for the same time");
        }
        discounts.createAndAddDiscount(start, end, percent, targetId, type);
        discounts.updatePricesForNewDiscounts(LocalDate.now());
        activity.log(Module.INVENTORY, targetId, "Added a discount of " + percent + "% from " + start + " to " + end);
    }
}
