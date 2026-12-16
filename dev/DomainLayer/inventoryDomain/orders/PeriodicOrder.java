package DomainLayer.inventoryDomain.orders;

import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;


public class PeriodicOrder {
    private int periodicId;// unique number for periodic order
    private SupplyOrder templateOrder; //the supply order template for execute order
    private final Set<DayOfWeek> daysOfWeek; //The day's week order
    private LocalDate lastOrderDate = null;
    private boolean hasDeliveryService;

    public PeriodicOrder(SupplyOrder templateOrder, Set<DayOfWeek> daysOfWeek, boolean hasDeliveryService) {
        this.templateOrder = templateOrder;
        this.daysOfWeek    = EnumSet.copyOf(daysOfWeek);
        this.hasDeliveryService = hasDeliveryService;
    }

    public int getPeriodicId() {
        return periodicId;
    }
    public void setPeriodicId(int periodicId) {this.periodicId = periodicId; }
    public Set<DayOfWeek> getSupplyDays(){
        return daysOfWeek;
    }
    public SupplyOrder getTemplateOrder(){return templateOrder;}
    public LocalDate getLastOrderDate(){
        return lastOrderDate;
    }
    public boolean gethasDeliveryService(){
        return hasDeliveryService;
    }
    public SupplyOrderStatus getStatus(){return templateOrder.getOrderStatus();}
    public void SetTemplateOrder(SupplyOrder newOrder){templateOrder = newOrder;}
    public void setLastDate(LocalDate date){ lastOrderDate = date;}
    public void updatePeriodicStatus(SupplyOrderStatus currentStatus){templateOrder.setOrderStatus(currentStatus);}
    public void updateProductPrice(int ProductID,double price){
        templateOrder.updateProductPrice(ProductID,price);
    }

    public String toString() {
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("EEEE, yyyy-MM-dd");
        StringBuilder sb = new StringBuilder();
        // 1st line: periodic order ID
        sb.append("Periodic Order ID: ").append(periodicId).append("\n");
        // 2nd line: supplier ID and name
        sb.append("Supplier ID: ").append(templateOrder.getSupplierID()).append("\n");
        // 3rd line: delivery days
        String days = daysOfWeek.stream()
                .map(DayOfWeek::name)
                .collect(Collectors.joining(", "));
        sb.append("Delivery Days: ").append(days).append("\n");
        // 4th line: delivery service availability
        sb.append("Delivery Service: ");
        if (gethasDeliveryService())
            sb.append("Provided by supplier").append("\n");
        else
            sb.append("Self-delivery required").append("\n");
        // 5th line: last order date
        sb.append("Last Order Date: ").append(lastOrderDate != null ? lastOrderDate.format(dateFmt) : "None").append("\n");
        // then order lines
        sb.append("Order Lines:");templateOrder.getLines().forEach(line -> sb.append("\n  - ").append(line.toString()));
        sb.append(String.format("\nTotal Periodic Order Price: %.2f₪", templateOrder.getTotalOrderPrice()));
        return sb.toString();
    }
}
