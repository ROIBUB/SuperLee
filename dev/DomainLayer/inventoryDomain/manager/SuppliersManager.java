package DomainLayer.inventoryDomain.manager;

import org.springframework.transaction.annotation.Transactional;

import DomainLayer.inventoryDomain.inventory.Product;
import DomainLayer.repository.inventoryRepo.SupplierProductDiscountRepository;
import DomainLayer.repository.inventoryRepo.SupplierRepository;
import DomainLayer.inventoryDomain.supplier.Supplier;
import DomainLayer.inventoryDomain.supplier.SupplierProductDiscount;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.util.*;
import java.util.stream.Collectors;

@Component
@Transactional(rollbackFor = Exception.class)
public class SuppliersManager {

    private final SupplierRepository supplierRepository;
    private final SupplierProductDiscountRepository supplierProductDiscountRepository;

    public SuppliersManager(SupplierRepository supplierRepository,SupplierProductDiscountRepository supplierProductDiscountRepository) {
        this.supplierRepository = supplierRepository;
        this.supplierProductDiscountRepository = supplierProductDiscountRepository;
    }


    public Supplier getSupplierByID(int id) {
        return supplierRepository.findById(id).orElse(null);
    }

    public void deleteProductFromSuppliers(int productID){
        supplierRepository.deleteProduct(productID);
        supplierProductDiscountRepository.deleteProduct(productID);
    }


    /**
     * Returns the SupplierProductDiscount (possibly a “no‐discount” placeholder)
     * for the cheapest supplier of product p in quantity qty,
     * or null if no supplier handles that product.
     */
    public SupplierProductDiscount findBestDiscount(Product p, int qty) {
        int pid = p.getProductID();
        SupplierProductDiscount bestDisc = null;
        double bestCost = Double.MAX_VALUE;

        List<Supplier> suppliers = supplierRepository.findAll();

        for (Supplier s : suppliers) {
            Double basePrice = s.getBasePriceFor(pid);
            if (basePrice == null) continue;

            if (basePrice < bestCost) {
                bestCost = basePrice;
                bestDisc = new SupplierProductDiscount(s.getSupplierID(), pid, Integer.MAX_VALUE, 0.0);
            }

            for (SupplierProductDiscount disc : supplierRepository.findDiscountsForSupplierAndProduct(s.getSupplierID(), pid)) {
                double cost = disc.effectiveCost(basePrice, qty);
                if (cost < bestCost) {
                    bestCost = cost;
                    bestDisc = disc;
                }
            }
        }
        return bestDisc;
    }

    public Set<DayOfWeek> getSupplyDaysBySupplierID(int supplierID) {
        return supplierRepository.findDeliveryDaysBySupplierId(supplierID);
    }

    public List<String> getAllSuppliersAsString(){
        return supplierRepository.findAll().stream()
                .map(Supplier::toString)
                .collect(Collectors.toList());
    }

    public int createSupplier(String name, boolean hasDeliveryService, Set<DayOfWeek> supplyDays,int ShipmentArea) {
        Supplier newSupplier = new Supplier(0, name, hasDeliveryService,ShipmentArea);
        newSupplier.setSupplyDays(new HashSet<>(supplyDays));

        supplierRepository.save(newSupplier);

        return newSupplier.getSupplierID();
    }
    public boolean addProductToSupplier(int supplierId, int productId, double basePrice) {
        return supplierRepository.addProdBySupplierID(supplierId,productId,basePrice);
    }
    public boolean addSupplierDiscount(int supplierId, int productId, int minQuantity, double discountPercent) {
        List<SupplierProductDiscount> discounts =  supplierProductDiscountRepository.findDiscountsForSupplierAndProduct(supplierId,productId);
            for (SupplierProductDiscount d: discounts){
                if(d.getMinQuantityForDiscount() == minQuantity && d.getDiscountPercent()== discountPercent)
                    return false;
            }
            SupplierProductDiscount d = supplierProductDiscountRepository.createSupplierDiscount(supplierId,productId,minQuantity,discountPercent);
            if(d != null)
                return true;
            else
                return false;
    }
    public boolean supplierExistsByID(int supplierId) {
        return supplierRepository.findById(supplierId).isPresent();
    }
}
