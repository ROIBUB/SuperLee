package DTO;

import DomainLayer.inventoryDomain.discount.DiscountTargetType;

import java.time.LocalDate;

public class DiscountDto {
    private int id;
    private LocalDate startDate;
    private LocalDate endDate;
    private DiscountTargetType targetType;
    private Integer targetId;
    private int percent;
    private boolean activated;

    public DiscountDto() {}

    public DiscountDto(int id, DiscountTargetType targetType, int targetId, int percent, LocalDate startDate, LocalDate endDate, boolean activated) {
        this.id = id;
        this.startDate = startDate;
        this.endDate = endDate;
        this.targetType = targetType;
        this.targetId = targetId;
        this.percent = percent;
        this.activated = activated;
    }

    public int getDiscountId() { return id; }
    public void setDiscountId(int id) { this.id = id; }

    public DiscountTargetType getTargetType() { return targetType; }
    public void setTargetType(DiscountTargetType targetType) { this.targetType = targetType; }

    public int getTargetid() { return targetId; }

    public int getPercent() { return percent; }
    public void setPercent(int percent) { this.percent = percent; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public boolean isActivated() { return activated; }
    public void setActivated(boolean activated) { this.activated = activated; }

}
