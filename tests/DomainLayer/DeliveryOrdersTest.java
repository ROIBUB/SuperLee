package DomainLayer;

import ServiceLayer.DeliveryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import support.DatabaseExtension;

import static org.junit.jupiter.api.Assertions.*;

/** Placing orders on a delivery. Branch 0 has the waiting orders 1 (supplier 1), 2 and 9 (supplier 5). */
@ExtendWith(DatabaseExtension.class)
class DeliveryOrdersTest {

    private DeliveryService deliveryService;
    private int deliveryId;

    @BeforeEach
    void createDeliveryFromBranch0() throws Exception {
        deliveryService = new DeliveryService();
        deliveryId = deliveryService.createNewDelivery();
        assertEquals(Status.success, deliveryService.setSourceForDelivery(deliveryId, 0));
    }

    private String requestStatus(int orderId) {
        return DatabaseExtension.jdbc().queryForObject(
                "SELECT status FROM deliveries.delivery_requests WHERE branch_id = 0 AND order_id = ?", String.class, orderId);
    }

    @Test
    void addingAnOrderMarksItAsAssigned() throws Exception {
        assertEquals(Status.success, deliveryService.addOrderToDelivery(deliveryId, 0, 2));
        assertEquals("ASSIGNED", requestStatus(2));
    }

    @Test
    void anAssignedOrderCannotBeAddedToAnotherDelivery() throws Exception {
        deliveryService.addOrderToDelivery(deliveryId, 0, 2);

        int secondDelivery = deliveryService.createNewDelivery();
        deliveryService.setSourceForDelivery(secondDelivery, 0);
        assertEquals(Status.invalidOrderStatus, deliveryService.addOrderToDelivery(secondDelivery, 0, 2));
    }

    @Test
    void removingAnOrderReturnsItToWaiting() throws Exception {
        deliveryService.addOrderToDelivery(deliveryId, 0, 2);
        deliveryService.addOrderToDelivery(deliveryId, 0, 1);

        assertEquals(Status.success, deliveryService.removeOrderFromDelivery(deliveryId, 0, 1));
        assertEquals("WAIT", requestStatus(1));
    }

    @Test
    void addingAllOrdersOfASupplierAssignsOnlyWaitingOrders() throws Exception {
        DatabaseExtension.jdbc().update("UPDATE deliveries.delivery_requests SET status = 'SENT' WHERE branch_id = 0 AND order_id = 9");

        assertEquals(Status.success, deliveryService.addAllOrdersBySupplier(deliveryId, 5));

        assertEquals("ASSIGNED", requestStatus(2));
        assertEquals("SENT", requestStatus(9));
    }

    @Test
    void unknownOrderIsReportedAsNotFound() throws Exception {
        assertEquals(Status.notFound, deliveryService.addOrderToDelivery(deliveryId, 0, 99999));
    }

    @Test
    void databaseStillRejectsAnUnknownStatus() {
        assertThrows(Exception.class, () -> DatabaseExtension.jdbc().update(
                "UPDATE deliveries.delivery_requests SET status = 'LOST' WHERE branch_id = 0 AND order_id = 2"));
    }
}
