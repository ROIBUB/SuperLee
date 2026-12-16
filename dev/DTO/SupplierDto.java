package DTO;

import java.time.DayOfWeek;
import java.util.*;

public class SupplierDto {
    private int supplierId;
    private String supplierName;
    private boolean hasDeliveryService;
    private int ShipmentArea;
    private Set<DayOfWeek> supplyDays;
    private Map<Integer, Double> productPricesByProdID;
    private List<SupplierProductDiscountDto> discounts;

    public SupplierDto() {}

    public SupplierDto(int supplierId, String supplierName, boolean hasDeliveryService,
                       Set<DayOfWeek> supplyDays, Map<Integer, Double> productPricesByProdID,
                       List<SupplierProductDiscountDto> discounts, int area) {
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.hasDeliveryService = hasDeliveryService;
        this.ShipmentArea = area;
        this.supplyDays = supplyDays;
        this.productPricesByProdID = productPricesByProdID;
        this.discounts = discounts;
    }

    public int getSupplierId() {return supplierId;}
    public void setSupplierId(int supplierId) {this.supplierId = supplierId;}
    public String getSupplierName() {return supplierName;}
    public void setSupplierName(String supplierName) {this.supplierName = supplierName;}
    public boolean hasDeliveryService() {return hasDeliveryService;}
    public void setHasDeliveryService(boolean hasDeliveryService) {this.hasDeliveryService = hasDeliveryService;}
    public Set<DayOfWeek> getSupplyDays() {return supplyDays;}
    public void setSupplyDays(Set<DayOfWeek> supplyDays) {this.supplyDays = supplyDays;}
    public Map<Integer, Double> getProductPrices() {return productPricesByProdID;}
    public void setProductPrices(Map<Integer, Double> productPricesByProdID) {this.productPricesByProdID = productPricesByProdID;}
    public List<SupplierProductDiscountDto> getDiscounts() {return discounts;}
    public void setDiscounts(List<SupplierProductDiscountDto> discounts) {this.discounts = discounts;}
    public int getShipmentArea(){ return ShipmentArea;}
    public void setShipmentArea(int area){if (area > 0) ShipmentArea = area;}
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Supplier ID: ").append(supplierId)
                .append(" | Name: ").append(supplierName)
                .append(" | Delivery: ").append(hasDeliveryService ? "Yes" : "No")
                .append(" | Shipment Area number: ").append(getShipmentArea())
                .append(" | Supply Days: ").append(supplyDays);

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
            for (SupplierProductDiscountDto d : discounts) {
                sb.append("\n    - ").append(d);
            }
        } else {
            sb.append("\n  No discounts.");
        }

        return sb.toString();
    }

}
