package DomainLayer.inventoryDomain.orders;

import java.time.LocalDate;
import java.util.List;

public class SaleOrder extends Order {
    private double totalCost;
    //constructor
    public SaleOrder(){
        super(LocalDate.now());
        this.totalCost=0;
    }
    //constructor
    public SaleOrder(LocalDate date){
        super(date);
        this.totalCost=0;
    }

    //constracor for uploading from db
    public SaleOrder(int orderId, LocalDate date, List<OrderLine> lines) {
        super(orderId, date, lines);
    }

    public double getTotalCost(){ return totalCost;}
    public void setTotalCost(double costPrice) {
        this.totalCost = costPrice;
    }
    public void addToTotalCost(double costPrice) {
        this.totalCost += costPrice;
    }


}
