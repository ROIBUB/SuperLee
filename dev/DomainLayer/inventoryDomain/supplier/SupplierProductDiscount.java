package DomainLayer.inventoryDomain.supplier;

public class SupplierProductDiscount {
    private final int supplierId;
    private final int      productId;
    private final int      minQuantityForDiscount;
    private final double   discountPercent;

    public SupplierProductDiscount(int supplierId, int productId,
                                   int minQuantityForDiscount,
                                   double discountPercent) {
        this.supplierId = supplierId;
        this.productId               = productId;
        this.minQuantityForDiscount  = minQuantityForDiscount;
        this.discountPercent         = discountPercent;
    }

    public int getProductID() {
        return productId;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public int getMinQuantityForDiscount() {
        return minQuantityForDiscount;
    }

    public double getDiscountPercent() {
        return discountPercent;
    }

    public double effectiveCost(double basePrice, int qty) {
        if (qty >= minQuantityForDiscount) {
            return basePrice * (1.0 - (discountPercent / 100.0));
        }
        return basePrice;
    }
    @Override
    public String toString() {
        return "Product ID: " + productId
                + " | Min Qty: " + minQuantityForDiscount
                + " | Discount: " + discountPercent + "%";
    }

}

