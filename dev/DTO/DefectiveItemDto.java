package DTO;

import java.time.LocalDate;

public class DefectiveItemDto {
    private int itemId;
    private int productId;
    private String defectType;
    private String description;
    private LocalDate defectDate;

    public DefectiveItemDto( int itemId, int productId, String defectType, String description, LocalDate defectDate) {
        this.itemId = itemId;
        this.productId = productId;
        this.defectType = defectType;
        this.description = description;
        this.defectDate = defectDate;
    }


    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }

    public String getDefectType() { return defectType; }
    public void setDefectType(String defectType) { this.defectType = defectType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getDefectDate() { return defectDate; }
    public void setDefectDate(LocalDate defectDate) { this.defectDate = defectDate; }
}
