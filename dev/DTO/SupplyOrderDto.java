package DTO;

import DomainLayer.inventoryDomain.orders.SupplyOrderStatus;
import DomainLayer.inventoryDomain.orders.SupplyOrderType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class SupplyOrderDto {
    private int orderId;
    private int supplierId;
    private LocalDate orderDate;
    private SupplyOrderStatus status;
    private SupplyOrderType type;
    private LocalDate arrivalDate; // יכול להיות null
    private List<OrderLineDto> lines = new ArrayList<>();

    public SupplyOrderDto() {}

    public SupplyOrderDto(int orderId, int supplierId, LocalDate orderDate,
                          SupplyOrderStatus status, SupplyOrderType type,LocalDate arrivalDate, List<OrderLineDto> lines) {
        this.orderId = orderId;
        this.supplierId = supplierId;
        this.orderDate = orderDate;
        this.status = status;
        this.type = type;
        this.arrivalDate = arrivalDate;
        this.lines = lines;
    }

    public int getOrderID() { return orderId; }
    public void setOrderID(int orderId) { this.orderId = orderId; }

    public int getSupplierId() { return supplierId; }
    public void setSupplierId(int supplierId) { this.supplierId = supplierId; }

    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }

    public SupplyOrderStatus getStatus() { return status; }
    public void setStatus(SupplyOrderStatus status) { this.status = status; }

    public SupplyOrderType getType() { return type; }
    public void setType(SupplyOrderType type) { this.type = type; }

    public LocalDate getArrivalDate() {return arrivalDate;}
    public void setArrivalDate(LocalDate arrivalDate) {this.arrivalDate = arrivalDate;}

    public List<OrderLineDto> getLines() { return lines; }
    public void setLines(List<OrderLineDto> lines) { this.lines = lines; }


}
