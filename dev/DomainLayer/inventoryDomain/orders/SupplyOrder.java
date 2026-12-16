package DomainLayer.inventoryDomain.orders;

import java.time.LocalDate;
import java.util.List;

public class SupplyOrder extends Order{
    private int supplierID;
    private String supplierName;
    private SupplyOrderStatus OrderStatus;
    private LocalDate ArrivalDate;
    private SupplyOrderType orderType;


    //constructor for menu create with today date by default
    public SupplyOrder(int supplierID, String supplierName,SupplyOrderType orderType) {
        super(LocalDate.now());
        this.supplierID = supplierID;
        this.supplierName = supplierName;
        this.OrderStatus = SupplyOrderStatus.Open;
        this.ArrivalDate = null;
        this.orderType = orderType;
    }

    // copy constructor
    public SupplyOrder(SupplyOrder order) {
        super(order.getOrderDate());
        this.supplierID = order.getSupplierID();
        this.supplierName = order.getSupplierName();
        this.OrderStatus = order.getOrderStatus();
        this.ArrivalDate = order.getArrivalDate();
        this.orderType = SupplyOrderType.PERIODIC;
        this.lines = order.getLines();
    }

    //constracor for uploading from db
    public SupplyOrder(int orderId, int supplierId, LocalDate orderDate,
                       SupplyOrderStatus status, SupplyOrderType type, List<OrderLine> lines) {
        super(orderId, orderDate, lines);
        this.supplierID = supplierId;
        this.OrderStatus = status;
        this.orderType = type;
    }

    // constructor for uploading from db without date (e.g. for periodic template)
    public SupplyOrder(int orderId, int supplierId,
                       SupplyOrderStatus status, SupplyOrderType type, List<OrderLine> lines) {
        super(orderId, lines);
        this.supplierID = supplierId;
        this.OrderStatus = status;
        this.orderType = type;
    }



    public int getSupplierID() {
        return supplierID;
    }
    public String getSupplierName() {
        return supplierName;
    }
    public SupplyOrderStatus getOrderStatus() {
        return OrderStatus;
    }
    public void setOrderStatus(SupplyOrderStatus newStatus) {
        this.OrderStatus = newStatus;
    }
    public SupplyOrderType getOrderType() {return orderType;}
    public void setArrivalDate(LocalDate date) {
        this.ArrivalDate = date;
    }
    public LocalDate getArrivalDate() {return ArrivalDate;}

    public void updateProductQuantity(int productID,int NewQuantity) {
        OrderLine ProductLine = findOrderLineByProductID(productID);
        ProductLine.setQuantity(NewQuantity);

    }

    public void updateProductPrice(int productID,double NewPrice) {
        OrderLine ProductLine = findOrderLineByProductID(productID);
        ProductLine.setPrice(NewPrice);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Supply Order ID: ").append(getOrderID()).append("\n");
        sb.append("Order Date: ").append(orderDate).append("\n");
        sb.append("Supplier ID: ").append(supplierID).append("\n");
        sb.append("Order Status: ").append(OrderStatus).append("\n");
        sb.append("Arrival Date: ").append(ArrivalDate).append("\n");
        sb.append("Order Lines:\n");

        for (OrderLine line : lines) {
            sb.append(line.toString()).append("\n");
        }

        sb.append(String.format("Total Order Price: %.2f₪", getTotalOrderPrice()));
        return sb.toString();
    }

}
