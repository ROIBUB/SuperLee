package test;

import DomainLayer.Status;
import DomainLayer.inventoryDomain.manager.InventoryManager;
import ServiceLayer.DeliveryService;
import ServiceLayer.OrderService;
import config.DatabaseConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ContextConfiguration;
import support.DatabaseExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The main business process, from a stock shortage to goods on the shelf, through the existing services. */
@ExtendWith(DatabaseExtension.class)
@SpringBootTest
@ContextConfiguration(classes = DatabaseConfig.class)
class CoreFlowTest {

    private static final int BRANCH = 0;

    @Autowired
    private OrderService orderService;
    @Autowired
    private InventoryManager inventoryManager;

    private String requestStatus(int orderId) {
        return DatabaseExtension.jdbc().queryForObject(
                "SELECT status FROM deliveries.delivery_requests WHERE branch_id = ? AND order_id = ?", String.class, BRANCH, orderId);
    }

    @Test
    void shortageIsOrderedDeliveredAndReceived() throws Exception {
        // Shortage -> supplier order -> delivery request
        Map<Integer, Integer> shortages = inventoryManager.getShortages();
        assertFalse(shortages.isEmpty());
        Map<Integer, String> orders = orderService.generateShortageOrders(BRANCH);
        assertFalse(orders.isEmpty());
        orders.keySet().forEach(id -> assertEquals("WAIT", requestStatus(id)));

        // Delivery with a driver and a truck
        DeliveryService deliveryService = new DeliveryService();
        int deliveryId = deliveryService.createNewDelivery();
        assertEquals(Status.success, deliveryService.setSourceForDelivery(deliveryId, BRANCH));
        assertEquals(Status.success, deliveryService.assignDriverForDelivery(deliveryId));
        assertEquals(Status.success, deliveryService.setTruckForDelivery(deliveryId, "TRUCK1"));

        // Orders are loaded and the truck leaves
        for (int orderId : orders.keySet()) {
            assertEquals(Status.success, deliveryService.addOrderToDelivery(deliveryId, BRANCH, orderId));
            assertEquals("ASSIGNED", requestStatus(orderId));
        }
        assertEquals(Status.success, deliveryService.dispatchDelivery(deliveryId));
        orders.keySet().forEach(id -> assertEquals("SENT", requestStatus(id)));

        // Arrival, goods receipt and stock update
        assertEquals(Status.success, deliveryService.reportArrival(deliveryId, BRANCH));
        for (int orderId : orders.keySet()) {
            assertEquals("ARRIVED", requestStatus(orderId));
            assertFalse(orderService.reportSupplyArrivalWithItems(orderId,
                    Collections.nCopies(orderService.getExpectedExpiryCount(orderId), LocalDate.now().plusMonths(6)), BRANCH).isEmpty());
        }
        for (int orderId : orders.keySet()) {
            for (int productId : DatabaseExtension.jdbc().queryForList(
                    "SELECT product_id FROM branch_0.supply_order_lines WHERE order_id = ?", Integer.class, orderId)) {
                assertFalse(inventoryManager.getShortages().containsKey(productId), "product " + productId + " is still missing");
            }
        }

        // Completion releases the truck and the driver
        assertEquals(Status.success, deliveryService.completeDelivery(deliveryId));
        assertEquals("completed", DatabaseExtension.jdbc().queryForObject(
                "SELECT status FROM deliveries.deliveries WHERE id = ?", String.class, deliveryId));
        assertEquals("Available", DatabaseExtension.jdbc().queryForObject(
                "SELECT status FROM deliveries.truck_schedule WHERE license_plate = 'TRUCK1'", String.class));
        assertEquals(0, DatabaseExtension.jdbc().queryForObject(
                "SELECT COUNT(*) FROM deliveries.driver_assignments WHERE assigned", Integer.class));
    }
}
