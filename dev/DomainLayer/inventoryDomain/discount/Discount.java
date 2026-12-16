package DomainLayer.inventoryDomain.discount;

import DomainLayer.inventoryDomain.discount.DiscountTargetType;

import java.time.LocalDate;

/**
 * Represents a discount applied to a specific product or category
 * within a defined date range.
 */
public class Discount {
    private int discountId;
    private LocalDate startDate;
    private LocalDate endDate;
    private int discountPercentage;
    private int targetID;
    private DiscountTargetType targetType;
    private boolean isActivated;


    public Discount(LocalDate startDate, LocalDate endDate, int discountPercentage, int targetId, DiscountTargetType targetType) {
        this.discountId = 0;
        this.startDate = startDate;
        this.endDate = endDate;
        this.discountPercentage = discountPercentage;
        this.targetID = targetId; // category or product id
        this.targetType = targetType;
        this.isActivated = false;
    }

    //constracor for loading from db
    public Discount(int discountId,LocalDate startDate, LocalDate endDate, int discountPercentage, int targetId, DiscountTargetType targetType, boolean isActivated) {
        this.discountId = discountId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.discountPercentage = discountPercentage;
        this.targetID = targetId; // category or product id
        this.targetType = targetType;
        this.isActivated = isActivated;
    }

    public int getDiscountId(){
        return discountId;
    }
    public void setDiscountId(int id){
        this.discountId = id;
    }
    public LocalDate getStartDate() {
        return startDate;
    }
    public LocalDate getEndDate() {
        return endDate;
    }
    public int getTargetId() {
        return targetID;
    }
    public int getPercentage(){
        return discountPercentage;
    }
    public DiscountTargetType getTargetType() {
        return targetType;
    }
    public double applyDiscount(double basePrice) {
        return basePrice * (1 - discountPercentage / 100.0);
    }
    public Discount getDiscount(){
        return this;
    }
    public boolean isActivated() {
        return isActivated;
    }
    public void setActivated() {
        this.isActivated = true;
    }
}
