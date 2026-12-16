package DomainLayer.inventoryDomain.inventory;

import java.time.LocalDate;

public class DefectiveItem {
    private int itemId;
    private int productId;
    private String defectType; 
    private String description;
    private LocalDate defectDate;

    public DefectiveItem(int itemId, int productId, String defectType, String description, LocalDate defectDate) {
        this.itemId = itemId;
        this.productId = productId;
        this.defectType = defectType;
        this.description = description;
        this.defectDate = defectDate;
    }

    public int getItemId() {
        return itemId;
    }
    public void setItemId(int itemId) {
        this.itemId = itemId;
    }
    public int getProductId() {return productId;}
    public String getDefectType() {
        return defectType;
    }
    public String getDescription() {
        return description;
    }
    public LocalDate getDefectDate() {
        return defectDate;
    }
}