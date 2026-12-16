package DomainLayer.inventoryDomain.reports;

import java.util.ArrayList;
import java.util.List;
import DomainLayer.inventoryDomain.inventory.Product;

/**
 * Report listing products that need reordering because they are below their
 * defined minimum threshold at the time of report creation.
 * Extends the base Report class for common formatting.
 */
public class ProductsToOrderReport extends Report {
    private final List<Product> snapshot;

    public ProductsToOrderReport(String createdBy, List<Product> productsToOrder) {
        super(createdBy);
        // take an immutable snapshot so later changes don’t affect this report
        this.snapshot = List.copyOf(productsToOrder);
    }

    /** Returns the products that were below threshold at snapshot time */
    @Override public boolean isEmpty() {
        return snapshot.isEmpty();
    }

    @Override protected String getTitle() {
        return "Products To Order Report";
    }

    @Override protected List<String> getBodyLines() {
        List<String> body = new ArrayList<>();
        for (Product p : snapshot) {
            body.add("Product ID            : " + p.getProductID());
            body.add("Product Name          : " + p.getProductName());
            body.add("Quantity In Store     : " + p.getQuantityInStore());
            body.add("Quantity In Warehouse : " + p.getQuantityInWarehouse());
            body.add("-------------------------------");
        }
        return body;
    }

    @Override protected String getEmptyMessage() {
        return "All products are above their reorder threshold.";
    }
}
