package DTO;
import java.time.LocalDate;

public class ItemDto {
    private int itemID;
    private int productId;
    private String location;
    private double buyPrice;
    private LocalDate expDate;

    public ItemDto(int itemID, int productId, String location, double buyPrice, LocalDate expDate) {
        this.itemID = itemID;
        this.productId = productId;
        this.location = location;
        this.buyPrice = buyPrice;
        this.expDate = expDate;
    }

    public int getItemID() {
        return itemID;
    }

    public int getProductId() {
        return productId;
    }

    public String getLocation() {
        return location;
    }

    public double getBuyPrice() {
        return buyPrice;
    }

    public LocalDate getExpDate() {
        return expDate;
    }

    public void setItemId(int itemID) {
        this.itemID = itemID;
    }
}

