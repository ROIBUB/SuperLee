package DTO;

public class SupplierProductDiscountDto {
    private int supplierId;
    private int productId;
    private int minQuantityForDiscount;
    private double discountPercent;

    public SupplierProductDiscountDto(int supplierId, int productId, int minQty, double discountPercent) {
        this.supplierId = supplierId;
        this.productId = productId;
        this.minQuantityForDiscount = minQty;
        this.discountPercent = discountPercent;
    }

    public int getSupplierId() { return supplierId; }
    public int getProductId() { return productId; }
    public int getMinQuantityForDiscount() { return minQuantityForDiscount; }
    public double getDiscountPercent() { return discountPercent; }
    public void setSupplierId(int supplierId) { this.supplierId = supplierId; }
}
