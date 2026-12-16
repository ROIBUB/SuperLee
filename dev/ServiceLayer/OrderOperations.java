package ServiceLayer;

import DataLayer.BranchContext;
import DataLayer.query.OrderQueries;
import DataLayer.query.OrderQueries.OrderDetails;
import DataLayer.query.OrderQueries.OrderLineRow;
import DataLayer.query.OrderQueries.PeriodicDetails;
import DataLayer.query.ProductQueries;
import DomainLayer.BusinessException;
import DomainLayer.inventoryDomain.manager.OrderManager;
import DomainLayer.inventoryDomain.manager.SuppliersManager;
import DomainLayer.inventoryDomain.orders.OrderLine;
import DomainLayer.inventoryDomain.orders.SupplyOrder;
import ServiceLayer.ActivityLog.Module;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Supply orders and suppliers of the current branch, changed through the API. */
@Service
@Transactional(rollbackFor = Exception.class)
public class OrderOperations {
    private final OrderManager orders;
    private final SuppliersManager suppliers;
    private final OrderQueries queries;
    private final ProductQueries products;
    private final ActivityLog activity;

    public OrderOperations(OrderManager orders, SuppliersManager suppliers, OrderQueries queries, ProductQueries products, ActivityLog activity) {
        this.orders = orders;
        this.suppliers = suppliers;
        this.queries = queries;
        this.products = products;
        this.activity = activity;
    }

    /** Orders products from one supplier and asks for a delivery. */
    public int createOrder(int supplierId, Map<Integer, Integer> quantityByProduct) {
        String supplier = queries.findSupplier(supplierId).supplier().name();
        int id = orders.addNewSupplyOrder(supplierId);
        quantityByProduct.forEach((productId, quantity) -> {
            if (!orders.addProductToSupplyOrder(id, productId, quantity)) {
                throw notSupplied(supplier, productId);
            }
        });
        orders.finalizeSupplyOrder(id, branch());
        activity.log(Module.ORDERS, id, "Ordered " + quantityByProduct.size() + " products from " + supplier);
        return id;
    }

    private BusinessException notSupplied(String supplier, int productId) {
        return BusinessException.rule(supplier + " does not supply " + products.findProduct(productId).name());
    }

    /** Orders everything that is missing from the cheapest suppliers. Products on an open shortage order are skipped. */
    public Collection<Integer> createShortageOrders() {
        Collection<Integer> ids = orders.generateShortageOrders(branch()).keySet();
        if (!ids.isEmpty()) {
            activity.log(Module.ORDERS, null, "Created " + ids.size() + " orders for missing products");
        }
        return ids;
    }

    /** Takes a delivered order into the warehouse. Possible once, after the delivery has arrived. */
    public void receive(int orderId, Map<Integer, LocalDate> expiryByProduct) {
        OrderDetails details = queries.findOrder(orderId);
        switch (details.order().stage()) {
            case "READY_TO_RECEIVE" -> { }
            case "RECEIVED" -> throw BusinessException.conflict("This order was already received");
            default -> throw BusinessException.conflict("The delivery of this order has not arrived yet");
        }
        Set<Integer> ordered = Set.copyOf(details.lines().stream().map(OrderLineRow::productId).toList());
        if (!expiryByProduct.keySet().equals(ordered)) {
            throw BusinessException.rule("Enter one expiry date for every product of the order");
        }
        // The domain expects the dates in the order of its own lines
        SupplyOrder order = orders.findSupplyOrderById(orderId);
        List<LocalDate> dates = order.getLines().stream().map(OrderLine::getProductID).map(expiryByProduct::get).toList();
        if (orders.receivedOrder(orderId, dates, branch()).isEmpty()) {
            throw BusinessException.conflict("This order was already received");
        }
        activity.log(Module.ORDERS, orderId, "Received order " + orderId + " with " + details.order().units() + " units");
    }

    public int createPeriodicOrder(int supplierId, Set<DayOfWeek> days, Map<Integer, Integer> quantityByProduct) {
        String supplier = queries.findSupplier(supplierId).supplier().name();
        if (!orders.getSupplyDaysForOrder(supplierId).containsAll(days)) {
            throw BusinessException.rule(supplier + " does not deliver on all of these days");
        }
        int id = orders.createPeriodicOrder(supplierId, days);
        quantityByProduct.forEach((productId, quantity) -> {
            if (!orders.addProductToPeriodic(id, productId, quantity, branch())) {
                throw notSupplied(supplier, productId);
            }
        });
        activity.log(Module.ORDERS, id, "Created a periodic order from " + supplier);
        return id;
    }

    /** Adds a product or changes its quantity. */
    public void setPeriodicQuantity(int periodicId, int productId, int quantity) {
        PeriodicDetails order = requireEditable(periodicId);
        boolean done = orders.prodExistInPeriodic(periodicId, productId)
                ? orders.updateProductQuantityInPeriodic(periodicId, productId, quantity, branch())
                : orders.addProductToPeriodic(periodicId, productId, quantity, branch());
        if (!done) {
            throw notSupplied(order.order().supplierName(), productId);
        }
        activity.log(Module.ORDERS, periodicId, "Changed periodic order " + periodicId);
    }

    public void removePeriodicProduct(int periodicId, int productId) {
        PeriodicDetails order = requireEditable(periodicId);
        if (!orders.prodExistInPeriodic(periodicId, productId)) {
            throw BusinessException.notFound("The product is not part of this order");
        }
        if (order.lines().size() == 1) {
            throw BusinessException.rule("The order needs at least one product. Cancel the order instead");
        }
        orders.removeProductFromPeriodic(periodicId, productId, branch());
        activity.log(Module.ORDERS, periodicId, "Changed periodic order " + periodicId);
    }

    public void deletePeriodicOrder(int periodicId) {
        requireEditable(periodicId);
        orders.deletePeriodicOrder(periodicId, branch());
        activity.log(Module.ORDERS, periodicId, "Cancelled periodic order " + periodicId);
    }

    private PeriodicDetails requireEditable(int periodicId) {
        PeriodicDetails order = queries.findPeriodicOrder(periodicId);
        if (!order.order().editable()) {
            throw BusinessException.conflict("The order is closed because it will be supplied tomorrow");
        }
        return order;
    }

    /** Orders the periodic orders that are supplied today and were closed yesterday. */
    public int generatePeriodicOrders() {
        int count = orders.generatePeriodicOrders(branch()).size();
        if (count > 0) {
            activity.log(Module.ORDERS, null, "Created " + count + " orders from periodic orders");
        }
        return count;
    }

    public int createSupplier(String name, boolean hasDelivery, Set<DayOfWeek> days, int shipmentArea) {
        int id = suppliers.createSupplier(name, hasDelivery, days, shipmentArea);
        activity.log(Module.SUPPLIERS, id, "Added the supplier " + name);
        return id;
    }

    public void addCatalogProduct(int supplierId, int productId, double price) {
        String supplier = queries.findSupplier(supplierId).supplier().name();
        String product = products.findProduct(productId).name();
        if (!suppliers.addProductToSupplier(supplierId, productId, price)) {
            throw BusinessException.conflict(supplier + " already supplies " + product);
        }
        activity.log(Module.SUPPLIERS, supplierId, supplier + " now supplies " + product);
    }

    public void addSupplierDiscount(int supplierId, int productId, int minQuantity, double percent) {
        OrderQueries.SupplierDetails supplier = queries.findSupplier(supplierId);
        String product = products.findProduct(productId).name();
        if (supplier.catalog().stream().noneMatch(row -> row.productId() == productId)) {
            throw BusinessException.rule(supplier.supplier().name() + " does not supply " + product);
        }
        if (supplier.agreements().stream().anyMatch(row -> row.productId() == productId && row.minQuantity() == minQuantity)) {
            throw BusinessException.conflict("There is already a discount for this quantity");
        }
        suppliers.addSupplierDiscount(supplierId, productId, minQuantity, percent);
        activity.log(Module.SUPPLIERS, supplierId, "Agreed on a discount with " + supplier.supplier().name() + " for " + product);
    }

    private static int branch() {
        return BranchContext.get();
    }
}
