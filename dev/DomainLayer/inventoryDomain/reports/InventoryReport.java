package DomainLayer.inventoryDomain.reports;

import java.util.ArrayList;
import java.util.List;
import DomainLayer.inventoryDomain.inventory.Product;
/**
 * Report detailing current inventory levels for products with positive stock.
 * Extends base Report
 */
public class InventoryReport extends Report {
    private List<Product> snapshot;

    public InventoryReport(String createdBy, List<Product> snapshot) {
        super(createdBy);
        // make immutable copy
        this.snapshot = List.copyOf(snapshot);
    }

    @Override public boolean isEmpty() {
        return snapshot.stream().noneMatch(p -> p.getTotalQuantity() > 0);
    }

    @Override protected String getTitle() {
        return "Inventory Report";
    }

    @Override protected List<String> getBodyLines() {
        List<String> body = new ArrayList<>();
        for (Product p : snapshot) {
            if (p.getTotalQuantity() > 0) {
                body.add("Product ID   : " + p.getProductID());
                body.add("Name         : " + p.getProductName());
                body.add("Category     : " + p.getMainCategory());
                body.add(String.format("In Store     : %d   In Warehouse: %d",
                        p.getQuantityInStore(), p.getQuantityInWarehouse()));
                body.add("-------------------------------");
            }
        }
        return body;
    }

    @Override protected String getEmptyMessage() {
        return "No products with positive stock to display.";
    }
}
