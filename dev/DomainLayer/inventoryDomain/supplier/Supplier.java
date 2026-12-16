package DomainLayer.inventoryDomain.supplier;

import java.time.DayOfWeek;
import java.util.*;

public class Supplier {
    private int supplierID;
    private String supplierName;
    private boolean hasDeliveryService;
    private int ShipmentArea;

    private Set<DayOfWeek> SupplyDays = new HashSet<>();
    public final Map<Integer, Double> productPricesByProdID = new HashMap<>(); //<key = productID,value = basePrice>
    private final List<SupplierProductDiscount> discounts = new ArrayList<>();

    public Supplier(int supplierID, String supplierName, boolean hasDeliveryService, int area) {
        this.supplierID   = supplierID;
        this.supplierName = supplierName;
        this.hasDeliveryService = hasDeliveryService;
        this.ShipmentArea = area;
    }

    public Supplier(String supplierName, boolean hasDeliveryService, int area){
        this.supplierName = supplierName;
        this.hasDeliveryService = hasDeliveryService;
        this.ShipmentArea = area;
    }

    // getters
    public int getSupplierID()       { return supplierID; }
    public String getSupplierName()  { return supplierName; }
    public boolean gethasDeliveryService(){ return hasDeliveryService;}
    public Double getBasePriceFor(int productId) {
        return productPricesByProdID.get(productId);
    }
    public List<SupplierProductDiscount> getDiscounts(){return discounts;}
    public Set<DayOfWeek> getSupplyDays(){
        return SupplyDays;
    }

    public void setSupplierID(int supplierID) {
        this.supplierID = supplierID;
    }

    public void setSupplyDays(Set<DayOfWeek> SupplyDays) {
        this.SupplyDays = SupplyDays;
    }
    public void setProductPrices(Map<Integer, Double> productPrices) {
        this.productPricesByProdID.clear();
    }
    public Map<Integer, Double> getProductPrices() {
        return productPricesByProdID;
    }
    public int getShipmentArea(){return ShipmentArea;}
    public void addDiscount(SupplierProductDiscount d) {
        discounts.add(d);
    }
    /*
    * Calculate the final unit price if exist SupplierDiscount for the current quantity , else return the basePrice
    * pass on all the supplierdiscount for this product and find the best discount and calculate the final price
    */
    public double getBestFinalUnitPrice(int productid,int quantity){
        double basePrice = getBasePriceFor(productid);
        double finalPrice = basePrice;
        List<SupplierProductDiscount> currDiscount = getDiscountsFor(productid);
        for(SupplierProductDiscount d : currDiscount){
            double p = d.effectiveCost(basePrice,quantity);
            if (p < finalPrice)
                finalPrice = p;
        }
        return finalPrice;
    }
    public List<SupplierProductDiscount> getDiscountsFor(int productID) {
        List<SupplierProductDiscount> result = new ArrayList<>();
        for (var d : discounts) {
            if (d.getProductID() == productID) {
                result.add(d);
            }
        }
        return result;
    }

    public boolean ExistInSupplierProducts(int productid){
        return productPricesByProdID.containsKey(productid);
    }
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Supplier ID: ").append(supplierID)
                .append(" | Name: ").append(supplierName)
                .append(" | Delivery: ").append(hasDeliveryService ? "Yes" : "No")
                .append(" | Supply Days: ").append(SupplyDays);

        if (productPricesByProdID != null && !productPricesByProdID.isEmpty()) {
            sb.append("\n  Products:");
            for (Map.Entry<Integer, Double> entry : productPricesByProdID.entrySet()) {
                sb.append("\n    - Product ID: ").append(entry.getKey())
                        .append(" | Base Price: ").append(entry.getValue());
            }
        } else {
            sb.append("\n  No products listed.");
        }

        if (discounts != null && !discounts.isEmpty()) {
            sb.append("\n  Discounts:");
            for (SupplierProductDiscount d : discounts) {
                sb.append("\n    - ").append(d);
            }
        } else {
            sb.append("\n  No discounts.");
        }

        return sb.toString();
    }
}


