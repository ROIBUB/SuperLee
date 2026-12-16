package test;

import support.DatabaseTest;
import DomainLayer.repository.DeliveryRepository;

import DomainLayer.Delivery;
import DomainLayer.DeliveryManager;
import DomainLayer.DeliveryStatus;
import DomainLayer.Status;
import DomainLayer.TruckManager;
import ServiceLayer.DeliveryService;
import ServiceLayer.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import support.DatabaseExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** An order can be received only after its delivery has reached the branch. */
@DatabaseTest
class DeliveryArrivalTest {

    private static final int BRANCH_0_ORDER = 2;
    private static final int BRANCH_1_ORDER = 9;

    @Autowired
    private OrderService orderService;

    @Autowired
    private DeliveryService deliveryService;
    @Autowired
    private DeliveryManager deliveryManager;
    @Autowired
    private TruckManager truckManager;
    @Autowired
    private DeliveryRepository deliveryRepository;

    private int deliveryId;

    @BeforeEach
    void dispatchADeliveryToBothBranches() throws Exception {
        deliveryId = deliveryService.createNewDelivery();
        deliveryService.setSourceForDelivery(deliveryId, 0);

        Delivery delivery = deliveryManager.getDeliveryById(deliveryId);
        delivery.setTruck(truckManager.findTruckByLicensePlate("TRUCK1"));
        delivery.setDriver("e_1_b0_Driver_A");
        delivery.setStatus(DeliveryStatus.assignedDriver);
        deliveryRepository.updateDelivery(delivery);

        assertEquals(Status.success, deliveryService.addOrderToDelivery(deliveryId, 0, BRANCH_0_ORDER));
        assertEquals(Status.success, deliveryService.addOrderToDelivery(deliveryId, 1, BRANCH_1_ORDER));
        assertEquals(Status.success, deliveryService.dispatchDelivery(deliveryId));
    }

    private List<LocalDate> expiryDates(int orderId) {
        return Collections.nCopies(orderService.getExpectedExpiryCount(orderId), LocalDate.now().plusMonths(6));
    }

    private int itemsInStock() {
        return DatabaseExtension.jdbc().queryForObject("SELECT COUNT(*) FROM branch_0.items", Integer.class);
    }

    @Test
    void aDispatchedOrderHasNotArrivedAndCannotBeReceived() {
        int before = itemsInStock();

        assertFalse(orderService.isSupplyOrderArrived(0, BRANCH_0_ORDER));
        assertTrue(orderService.reportSupplyArrivalWithItems(BRANCH_0_ORDER, expiryDates(BRANCH_0_ORDER), 0).isEmpty());

        assertEquals(before, itemsInStock());
        assertEquals("Ordered", DatabaseExtension.jdbc().queryForObject(
                "SELECT order_status FROM branch_0.supply_orders WHERE order_id = ?", String.class, BRANCH_0_ORDER));
    }

    @Test
    void anOrderThatWasNeverDispatchedCannotBeReceived() {
        assertTrue(orderService.reportSupplyArrivalWithItems(1, expiryDates(1), 0).isEmpty());
    }

    @Test
    void arrivalIsReportedSeparatelyForEachBranch() throws Exception {
        assertEquals(Status.success, deliveryService.reportArrival(deliveryId, 0));

        assertTrue(orderService.isSupplyOrderArrived(0, BRANCH_0_ORDER));
        assertFalse(orderService.isSupplyOrderArrived(1, BRANCH_1_ORDER));
        assertEquals(Status.noOrders, deliveryService.reportArrival(deliveryId, 0));
    }

    @Test
    void anArrivedOrderIsAddedToTheStock() throws Exception {
        int before = itemsInStock();
        int ordered = DatabaseExtension.jdbc().queryForObject(
                "SELECT SUM(quantity) FROM branch_0.supply_order_lines WHERE order_id = ?", Integer.class, BRANCH_0_ORDER);
        deliveryService.reportArrival(deliveryId, 0);

        assertFalse(orderService.reportSupplyArrivalWithItems(BRANCH_0_ORDER, expiryDates(BRANCH_0_ORDER), 0).isEmpty());

        assertEquals(before + ordered, itemsInStock());
    }

    @Test
    void aDeliveryIsCompletedOnlyAfterAllItsOrdersArrived() throws Exception {
        deliveryService.reportArrival(deliveryId, 0);
        assertEquals(Status.ordersNotArrived, deliveryService.completeDelivery(deliveryId));

        deliveryService.reportArrival(deliveryId, 1);
        assertEquals(Status.success, deliveryService.completeDelivery(deliveryId));
    }

    @Test
    void theDeliveryCanContinueAfterARestart() throws Exception {

        Delivery reloaded = deliveryManager.getDeliveryById(deliveryId);
        assertEquals(2, reloaded.getOrdersReports().size());
        assertEquals(LocalDate.now(), reloaded.getDeliveryDate());
        assertTrue(deliveryService.showDeliveryReport(deliveryId).contains("orderId=" + BRANCH_0_ORDER));

        assertEquals(Status.success, deliveryService.reportArrival(deliveryId, 0));
        assertEquals(Status.success, deliveryService.reportArrival(deliveryId, 1));
        assertEquals(Status.success, deliveryService.completeDelivery(deliveryId));
    }
}
