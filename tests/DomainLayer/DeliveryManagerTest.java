package DomainLayer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import support.DatabaseExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(DatabaseExtension.class)
class DeliveryManagerTest {

    private DeliveryManager deliveryManager;
    private TruckManager truckManager;

    @BeforeEach
    void setUp() {
        deliveryManager = DeliveryManager.getInstance();
        truckManager = TruckManager.getInstance();
        truckManager.restartTruckSchedule();
    }

    @Test
    void testDelayOrders() {
        Status status = deliveryManager.delayOrdersForNextSupplierDay();
        assertEquals(Status.success, status);
    }

    @Test
    void testOverWeightOrders() throws Exception {
        // TRUCK1 weighs 3500 and may weigh 10000 at most
        DatabaseExtension.jdbc().update("UPDATE deliveries.delivery_requests SET total_weight = 4000 WHERE order_id = 2");

        Delivery delivery = deliveryManager.createNewDelivery();
        Truck truck = truckManager.findTruckByLicensePlate("TRUCK1");
        delivery.setShiftID(10);
        delivery.setSourceAdress("0");
        delivery.setTruck(truck);
        delivery.setDriver("");
        int deliveryId = delivery.getDeliveryID();

        Status status1 = deliveryManager.addOrderToDelivery(deliveryId, 0, 2);
        Status status2 = deliveryManager.addOrderToDelivery(deliveryId, 1, 2);

        assertEquals(Status.success, status1);
        assertEquals(Status.success, status2);

        boolean bool = deliveryManager.canCreateDelivery(deliveryId);
        assertFalse(bool);
    }
}
