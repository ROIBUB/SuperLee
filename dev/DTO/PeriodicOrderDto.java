package DTO;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;


public class PeriodicOrderDto {
    private int periodicId;
    private SupplyOrderDto templateOrder; // כולל orderId, supplierId, status, lines וכו'
    private Set<DayOfWeek> supplyDays;
    private LocalDate lastSupplied;
    private boolean hasDelivery;

    // --- Constructors ---

    public PeriodicOrderDto(int periodicId,
                            SupplyOrderDto templateOrder,
                            Set<DayOfWeek> supplyDays,
                            LocalDate lastSupplied,
                            boolean hasDelivery) {
        this.periodicId = periodicId;
        this.templateOrder = templateOrder;
        this.supplyDays = supplyDays;
        this.lastSupplied = lastSupplied;
        this.hasDelivery = hasDelivery;
    }

    public PeriodicOrderDto() {
        // default constructor
    }

    // --- Getters & Setters ---

    public int getPeriodicId() {
        return periodicId;
    }

    public void setPeriodicId(int periodicId) {
        this.periodicId = periodicId;
    }

    public SupplyOrderDto getTemplateOrder() {
        return templateOrder;
    }

    public void setTemplateOrder(SupplyOrderDto templateOrder) {
        this.templateOrder = templateOrder;
    }

    public Set<DayOfWeek> getSupplyDays() {
        return supplyDays;
    }

    public void setSupplyDays(Set<DayOfWeek> supplyDays) {
        this.supplyDays = supplyDays;
    }

    public LocalDate getLastSupplied() {
        return lastSupplied;
    }

    public void setLastSupplied(LocalDate lastSupplied) {
        this.lastSupplied = lastSupplied;
    }

    public boolean isHasDelivery() {
        return hasDelivery;
    }

    public void setHasDelivery(boolean hasDelivery) {
        this.hasDelivery = hasDelivery;
    }
}
