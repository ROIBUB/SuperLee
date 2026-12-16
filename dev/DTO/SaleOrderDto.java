package DTO;

import java.time.LocalDate;
import java.util.List;

public class SaleOrderDto {
    private int orderId;
    private LocalDate date;
    private List<OrderLineDto> lines;
    private double totalCost;

    public SaleOrderDto() {}

    public SaleOrderDto(int orderId, double totalCost, LocalDate date, List<OrderLineDto> lines) {
        this.orderId = orderId;
        this.totalCost = totalCost;
        this.date = date;
        this.lines = lines;
    }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public List<OrderLineDto> getLines() { return lines; }
    public void setLines(List<OrderLineDto> lines) { this.lines = lines; }

    public double getTotalCost() { return totalCost; }
    public void setTotalCost(double totalCost) { this.totalCost = totalCost; }
}
