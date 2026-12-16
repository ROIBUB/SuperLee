package DomainLayer.inventoryDomain.inventory;

import java.time.LocalDate;
/**
 * Represents a single inventory item instance, tracking its product,
 * storage location, purchase price, and expiration date.
 */
public class Item {
    private int itemID;
    private int productID;
    private LocationType location;
    private double buyPrice;
    private LocalDate expDate;

    public Item(int product, LocationType location, double buyPrice, LocalDate expDate) {
        this.productID = product;
        this.location = location;
        this.buyPrice = buyPrice;
        this.expDate = expDate;

    }
    //constractor for uploading from db
    public Item(int itemID, int productID, String location, double buyPrice, LocalDate expDate) {
        this.itemID = itemID;
        this.productID = productID;
        this.location = LocationType.valueOf(location);
        this.buyPrice = buyPrice;
        this.expDate = expDate;
    }

    public int getItemID() {return itemID;}
    public void setItemID(int itemID) {this.itemID = itemID;}
    public int getProductId() {return productID;}
    public LocationType getLocation() {return location;}
    public void setLocation(LocationType location) {this.location = location;}
    public double getBuyPrice() {return buyPrice;}
    public LocalDate getExpDate() {return expDate;}
    public int getProductID() {return this.productID;}

    public String toString() {
        return "Item ID: " + itemID +
                ", Product: " + productID +
                ", Location: " + location +
                ", Buy Price: " + buyPrice +
                ", Expiry: " + expDate;
    }
}
