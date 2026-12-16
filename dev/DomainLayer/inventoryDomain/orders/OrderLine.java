package DomainLayer.inventoryDomain.orders;

public class OrderLine {
    //private Product product;
    private int productId;
    private String productName; // חדש
    private int quantity;
    private double unitPrice;

    /**
     * Constructs a new order line.
     */
    public OrderLine(int productId, String productName, int quantity, double unitPrice) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    /**
     * Copy constructor: creates a new OrderLine with the same product, quantity, and unit price.
     */
    public OrderLine(OrderLine original) {
        this.productId = original.getProductID();
        this.productName = original.getProductName();
        this.quantity = original.getQuantity();
        this.unitPrice = original.getUnitPrice();
    }


    public int getProductID() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getProductName() {
        return productName;
    }

    public double getUnitPrice() {
        return unitPrice;
    }
    public void setQuantity(int quantity){
        if (quantity >= 0)
            this.quantity = quantity;
    }

    public void setPrice(double newPrice){
        if (newPrice >= 0)
            this.unitPrice = newPrice;
    }
    public void increaseQuantityBy1(){
        setQuantity(quantity+1);
    }
    public double getTotalPrice(){
        return unitPrice * quantity;
        }

    @Override
    public String toString() {
        return String.format(
                "Product ID: %s, Product Name: %s, Quantity: %d, Unit Price: %.2f₪",
                productId,
                productName,
                quantity,
                unitPrice
        );
    }

}
