package ServiceLayer;

import DomainLayer.inventoryDomain.manager.OrderManager;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.*;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
public class OrderService {
    private final OrderManager orderManager;

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public OrderService(OrderManager orderManager) {
        this.orderManager = orderManager;
        initScheduler();
    }

    public void initScheduler() {
        scheduleDailyClosure(18, 14);
    }

    private void scheduleDailyClosure(int hour, int minute) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime firstRun = now
                .withHour(hour)
                .withMinute(minute)
                .withSecond(0)
                .withNano(0);
        if (!firstRun.isAfter(now)) {
            firstRun = firstRun.plusDays(1);
        }
        long initialDelay = Duration.between(now, firstRun).toMillis();
        long period = Duration.ofDays(1).toMillis();

        scheduler.scheduleAtFixedRate(
                () -> orderManager.closePeriodicOrdersForTomorrow(),
                initialDelay,
                period,
                TimeUnit.MILLISECONDS
        );
    }

    //when we close the application
    public void shutdownScheduler() {
        scheduler.shutdown();
    }

    // === Supply order methods ===
    public int createSupplyOrder(int supplierId) {
        return orderManager.addNewSupplyOrder(supplierId);
    }
    public boolean addSupplyLine(int supplyOrderID, int productID, int quantity) {return orderManager.addProductToSupplyOrder(supplyOrderID, productID, quantity);}
    public List<String> getAllSuppliesSummaries() {
        return orderManager.getAllSuppliesAsString();
    }
    public void completeSupply(int supplyOrderID,int branchID) {
        orderManager.finalizeSupplyOrder(supplyOrderID,branchID);
    }
    public List<String> getOrderDetailsInRange(String OrderType, LocalDate from, LocalDate to) {return orderManager.SupplyOrdersByRange(from, to);}
    public List<String> getSupplyHistoryPrices(int productID) {return orderManager.getSupplyHistoryForProduct(productID);}
    public String getSupplyOrderDetails(int OrderID) {return orderManager.showSupplyOrderByID(OrderID);}
    public List<String> getSupplyOrdersBySupplierId(int supplierId) {return orderManager.getSupplyOrdersBySupplierId(supplierId);}
    public int getExpectedExpiryCount(int supplyOrderId) {
        var order = orderManager.findSupplyOrderById(supplyOrderId);
        if (order == null) return 0;
        return order.getLines().size();
    }

    // === Periodic orders ===
    public boolean SupplyOrderIdExist(int OrderID){
        return orderManager.findSupplyOrderById(OrderID) != null;
    }
    public Map<Integer,List<Integer>> reportSupplyArrivalWithItems(int OrderId,List<LocalDate> expiries,int branchId){return orderManager.receivedOrder(OrderId,expiries,branchId);}
    public String getPeriodicOrderDetails(int OrderID) {
        return orderManager.showPeriodicOrderByID(OrderID);
    }
    public boolean PeriodicOrderIdExist(int orderID){
        return orderManager.periodicExist(orderID);
    }
    public Set<DayOfWeek> getSupplyDaysBySupplierID(int SupplierID){return orderManager.getSupplyDaysForOrder(SupplierID);}
    public boolean PeriodicOpen(int periodicID){
        return orderManager.canEditPeriodic(periodicID);
    }
    public boolean emprtyPeriodic(int periodicId) {
        return orderManager.emptyPeriodicOrder(periodicId);
    }
    public int createPeriodicOrder(int supplierId,Set<DayOfWeek> supplydays) {return orderManager.createPeriodicOrder(supplierId,supplydays);}
    public Map<Integer,String> generatePeriodicForToday(int branchId){return orderManager.generatePeriodicOrders(branchId);}

    public boolean addPeriodicOrderLine(int PeriodicOrderID, int productID, int quantity,int branchID) {
        return orderManager.addProductToPeriodic(PeriodicOrderID, productID, quantity,branchID);
    }
    public boolean updateQntProdPeriodic(int PeriodicOrderID, int productID, int quantity,int branchID) {
        if (quantity < 1 ) return false;
        return orderManager.updateProductQuantityInPeriodic(PeriodicOrderID, productID, quantity,branchID);
    }
    public boolean existProdPeriodic(int PeriodicOrderID, int productID){return orderManager.prodExistInPeriodic(PeriodicOrderID,productID);}

    public boolean removeProdPeriodic(int PeriodicOrderID, int productID,int branchID) {
        return orderManager.removeProductFromPeriodic(PeriodicOrderID, productID,branchID);
    }
    public boolean deletePeriodic(int id,int branchID){
        return orderManager.deletePeriodicOrder(id,branchID);
    }

    //--------------shortages------------------
    public Map<Integer,String> generateShortageOrders(int branchId) {return orderManager.generateShortageOrders(branchId);}
    public boolean isSupplyOrderArrived(int branchId, int orderId) {
        return orderManager.isSupplyOrderArrived(branchId, orderId);
    }

}





