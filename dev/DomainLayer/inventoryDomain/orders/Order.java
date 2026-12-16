package DomainLayer.inventoryDomain.orders;

import DomainLayer.inventoryDomain.inventory.Product;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

public abstract class Order {

    private int OrderID;
    protected LocalDate orderDate;
    protected List<OrderLine> lines;

    public Order(LocalDate orderDate) {
        this.orderDate = orderDate;
        this.lines = new ArrayList<>();
    }
    public Order(int orderID, List<OrderLine> Orderlines){
        this.OrderID = orderID;
        this.orderDate = LocalDate.now();
        this.lines = new ArrayList<>();
        if (Orderlines!=null)
            for (OrderLine line : Orderlines){
                lines.add(new OrderLine(line));
        }
    }

    public Order(int orderId, LocalDate date, List<OrderLine> lines) {
        this.OrderID = orderId;
        this.orderDate = date;
        this.lines = lines;
    }

    public void setLines(List<OrderLine> lines) {
        this.lines = lines;
    }
    public int getOrderID() {return OrderID;}
    public void setOrderID(int OrderID) {this.OrderID = OrderID;}
    public LocalDate getOrderDate() {
        return orderDate;
    }
    public List<OrderLine> getLines() {return lines;}
    public void addLine(OrderLine OrderLine) {lines.add(OrderLine);}

    public void addOrderLine(Product product, int quantity, double unitPrice) {
        if (quantity > 0 && unitPrice > 0){
            OrderLine line = new OrderLine(product.getProductID(), product.getProductName(), quantity, unitPrice);
            lines.add(line);
        }
    }

    public OrderLine addAndReturnOrderLine(Product product, int quantity, double unitPrice) {
        if (quantity > 0 && unitPrice > 0){
            OrderLine line = new OrderLine(product.getProductID(), product.getProductName(), quantity, unitPrice);
            lines.add(line);
            return line;
        }
        return null;
    }

    public double getTotalOrderPrice(){
        return lines.stream()
                .mapToDouble(OrderLine::getTotalPrice)
                .sum();
    }
    public OrderLine findOrderLineByProductID(int productID) {
        for (OrderLine line : lines) {
            if (line.getProductID() == productID) {
                return line; // Return the OrderLine if product is found
            }
        }
        return null; // Return null if product is not found
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Order ID: ").append(OrderID).append("\n");
        sb.append("Order Date: ").append(orderDate).append("\n");
        sb.append("Order Lines:\n");

        for (OrderLine line : lines) {
            sb.append(line.toString()).append("\n");
        }

        sb.append(String.format("Total Order Price: %.2f₪", getTotalOrderPrice()));
        return sb.toString();
    }
}
