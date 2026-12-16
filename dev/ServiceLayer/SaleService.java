package ServiceLayer;


import DomainLayer.inventoryDomain.manager.SalesManager;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
@Service
public class SaleService {
    private final SalesManager salesManager;
    public SaleService(SalesManager salesManager) {
        this.salesManager = salesManager;
    }
    // === Sale order methods ===

    public int createSaleOrder() {
        return salesManager.addNewSale();
    }

    public boolean addItemToNewSale(int itemID) {
        return salesManager.addItemToNewSale(itemID);
    }

    public double completeSale(int saleOrderID) {
        return salesManager.finalizeSale(saleOrderID);
    }

    public List<String> getAllSalesSummaries() {
        return salesManager.getAllSalesAsString();
    }

    public String getSaleOrderDetails(int OrderID) {
        return salesManager.showSaleOrderByID(OrderID);
    }

    public List<String> getTopSellingProducts(int topN) {
        return salesManager.getTopSellingProductsAsStrings(topN);
    }

    public List<String> getLeastSellingProducts(int bottomN) {
        return salesManager.getLeastSellingProductsAsStrings(bottomN);
    }

    public List<String> getProductNotSale(int days) {
        return salesManager.getUnsoldProductsInLastNDays(days);
    }
    public List<String> getOrderDetailsInRange(String OrderType, LocalDate from, LocalDate to) {
        return salesManager.SaleOrdersByRange(from, to);
    }

}
