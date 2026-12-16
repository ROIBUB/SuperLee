package DomainLayer;

import ServiceLayer.DeliveryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import support.DatabaseExtension;

import static org.junit.jupiter.api.Assertions.*;

/** Booking and releasing trucks and drivers. TRUCK1, TRUCK2, TRUCK5 and TRUCK6 need a Driver_A. */
@ExtendWith(DatabaseExtension.class)
class DeliveryResourcesTest {

    private DeliveryService deliveryService;

    @BeforeEach
    void setUp() {
        deliveryService = new DeliveryService();
    }

    private int plannedDelivery() throws Exception {
        int id = deliveryService.createNewDelivery();
        assertEquals(Status.success, deliveryService.setSourceForDelivery(id, 0));
        assertEquals(Status.success, deliveryService.assignDriverForDelivery(id));
        return id;
    }

    private void deliverOrder(int deliveryId, int orderId) throws Exception {
        assertEquals(Status.success, deliveryService.addOrderToDelivery(deliveryId, 0, orderId));
        assertEquals(Status.success, deliveryService.dispatchDelivery(deliveryId));
        assertEquals(Status.success, deliveryService.reportArrival(deliveryId, 0));
        assertEquals(Status.success, deliveryService.completeDelivery(deliveryId));
    }

    private String truckStatus(String truck) {
        return DatabaseExtension.jdbc().queryForObject(
                "SELECT status FROM deliveries.truck_schedule WHERE license_plate = ?", String.class, truck);
    }

    private boolean isBooked(String driver) {
        return Boolean.TRUE.equals(DatabaseExtension.jdbc().queryForObject(
                "SELECT assigned FROM deliveries.driver_assignments WHERE driver_name = ?", Boolean.class, driver));
    }

    @Test
    void aBookedTruckIsNotAvailableToAnotherDelivery() throws Exception {
        int first = plannedDelivery();
        assertEquals(Status.success, deliveryService.setTruckForDelivery(first, "TRUCK1"));

        assertEquals(Status.truckUnavailable, deliveryService.setTruckForDelivery(plannedDelivery(), "TRUCK1"));
    }

    @Test
    void completingADeliveryReleasesItsTruckAndDriver() throws Exception {
        int first = plannedDelivery();
        assertEquals(Status.success, deliveryService.setTruckForDelivery(first, "TRUCK1"));
        String driver = deliveryService.getDriverName(first);
        assertEquals("Assigned", truckStatus("TRUCK1"));
        assertTrue(isBooked(driver));

        deliverOrder(first, 2);

        assertEquals("Available", truckStatus("TRUCK1"));
        assertFalse(isBooked(driver));
    }

    @Test
    void theSameTruckAndDriverCanMakeASecondDeliveryInTheSameShift() throws Exception {
        int first = plannedDelivery();
        deliveryService.setTruckForDelivery(first, "TRUCK1");
        String driver = deliveryService.getDriverName(first);
        deliverOrder(first, 2);

        int second = plannedDelivery();
        assertEquals(Status.success, deliveryService.setTruckForDelivery(second, "TRUCK1"));
        assertEquals(driver, deliveryService.getDriverName(second));
        deliverOrder(second, 1);
    }

    @Test
    void replacingATruckReleasesTheFirstOne() throws Exception {
        int delivery = plannedDelivery();
        deliveryService.setTruckForDelivery(delivery, "TRUCK1");
        assertEquals(Status.success, deliveryService.setTruckForDelivery(delivery, "TRUCK2"));

        assertEquals("Available", truckStatus("TRUCK1"));
        assertEquals("Assigned", truckStatus("TRUCK2"));
    }

    @Test
    void aTruckThatIsTooSmallIsNotBooked() throws Exception {
        int delivery = plannedDelivery();
        deliveryService.setTruckForDelivery(delivery, "TRUCK1");
        // TRUCK1 can carry 6500, TRUCK2 only 5000
        DatabaseExtension.jdbc().update("UPDATE deliveries.delivery_requests SET total_weight = 6000 WHERE branch_id = 0 AND order_id = 2");
        deliveryService.addOrderToDelivery(delivery, 0, 2);

        assertEquals(Status.overWeight, deliveryService.setTruckForDelivery(delivery, "TRUCK2"));

        assertEquals(0, DatabaseExtension.jdbc().queryForObject(
                "SELECT COUNT(*) FROM deliveries.truck_schedule WHERE license_plate = 'TRUCK2'", Integer.class));
        assertEquals("Assigned", truckStatus("TRUCK1"));
        assertEquals("TRUCK1", DeliveryManager.getInstance().getDeliveryById(delivery).getTruck().getLicensePlate());
    }
}
