package ServiceLayer;


import DomainLayer.inventoryDomain.manager.SuppliersManager;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

@Service
public class SuppliersService {
    private final SuppliersManager suppliersManager;
    public SuppliersService(SuppliersManager suppliersManager){
        this.suppliersManager = suppliersManager;
    }

    public List<String> getAllSuppliers() {
        return suppliersManager.getAllSuppliersAsString();
    }
    public int createSupplier(String name, boolean hasDeliveryService, Set<DayOfWeek> supplyDays, int area) {
        return suppliersManager.createSupplier(name, hasDeliveryService, supplyDays,area);
    }
    public boolean addProductToSupplier(int supplierId, int productId, double basePrice) {
        return suppliersManager.addProductToSupplier(supplierId, productId, basePrice);
    }
    public boolean addSupplierDiscount(int supplierId, int productId, int minQuantity, double discountPercent) {
        return suppliersManager.addSupplierDiscount(supplierId, productId, minQuantity, discountPercent);
    }
    public boolean supplierExists(int supplierId) {
        return suppliersManager.supplierExistsByID(supplierId);
    }

}
