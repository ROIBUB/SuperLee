package DomainLayer;



import DataLayer.DatabaseConnector;
import DataLayer.JdbcDeliveryRequestDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.SQLException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;


class DeliveryManagerTest {

    private DeliveryManager deliveryManager;
    private TruckManager truckManager;
    private DeliveryRequestRepository deliveryRequestRepository;
    private static JdbcTemplate jdbcTemplate;
    private final DeliveryRepository deliveryRepository = new DeliveryRepository();

    @BeforeEach
    void setUp() throws SQLException {
        DatabaseConnector.initialize("config.properties");
        deliveryManager = DeliveryManager.getInstance();
        DatabaseConnector.initialize("config.properties");
        jdbcTemplate = new JdbcTemplate(DatabaseConnector.getDataSource());
        this.deliveryRequestRepository = new DeliveryRequestRepository(new JdbcDeliveryRequestDao(jdbcTemplate));
        deliveryManager.setDeliveryRequestRepository(deliveryRequestRepository);
        truckManager = TruckManager.getInstance();
//        deliveryManager.restartSystem();
        truckManager.restartTruckSchedule();

    }

    @Test
    void testDelayOrders() throws SQLException, InterruptedException {
        Status status = deliveryManager.delayOrdersForNextSupplierDay();
        assertEquals(Status.success, status);
    }

    @Test
    void testOverWeightOrders() throws Exception {
        Delivery delivery = deliveryManager.createNewDelivery();
        Truck truck = truckManager.findTruckByLicensePlate("TRUCK1");
        delivery.setShiftID(10);
        delivery.setSourceAdress("0");
        delivery.setTruck(truck);
        delivery.setDriver("");
        int deliveryId = delivery.getDeliveryID();

        Status status1 = deliveryManager.addOrderToDelivery(deliveryId, 0,10000);
        Status status2 = deliveryManager.addOrderToDelivery(deliveryId, 1,10002);

        assertEquals(Status.success, status1);
        assertEquals(Status.success, status2);

        boolean bool = deliveryManager.canCreateDelivery(deliveryId);
        assertFalse(bool);

    }
//
//    @Test
//    void testCreateNewDelivery() throws Exception {
//        Delivery delivery = deliveryManager.createNewDelivery();
//        Delivery delivery1 = deliveryManager.createNewDelivery();
//        assertNotNull(delivery, "Delivery should not be null after creation");
//        assertEquals("planned", delivery.getStatus().toString(), "New delivery should be in Planned status");
//    }
//
//    @Test
//    void testSetDeliveryDate() throws Exception {
//        Delivery delivery = deliveryManager.createNewDelivery();
//        deliveryManager.setDeliveryTimes(delivery.getDeliveryID(), 1, "10:00", "11:00");
//
//        assertEquals(0, delivery.getShiftID(), "Delivery date should be set correctly");
//    }
//
//    @Test
//    void testAssignTruckToDelivery() throws Exception {
//        Delivery delivery = deliveryManager.createNewDelivery();
//        deliveryManager.setDeliveryTimes(delivery.getDeliveryID(), 1, "10:00", "11:00");
//        String truckLicense = "TRUCK1";
//
//        deliveryManager.setTruckForDelivery(delivery.getDeliveryID(), truckLicense);
//
//        assertEquals(truckLicense, delivery.getTruck().getLicensePlate(), "Truck license should be assigned correctly");
//    }
//
//    @Test
//    void testAssignSourceAddress() throws Exception {
//        Delivery delivery = deliveryManager.createNewDelivery();
//
//        deliveryManager.setSourceForDelivery(delivery.getDeliveryID(), 0);
//
//        assertEquals(0, delivery.getSource(), "Source address should be assigned correctly");
//    }

//    @Test
//    void testAssignDestinations() throws Exception {
//        Delivery delivery = deliveryManager.createNewDelivery();
//
//        Branch b0 = BranchController.getInstance(new BranchRepository()).findBranchById(0);
//
//        deliveryManager.addDestination(delivery.getDeliveryID(), 0);
//
//        Status status = deliveryManager.canRemoveDestination(delivery.getDeliveryID(), 0);
//        Set<Branch> actualDestinations = delivery.getDestinations().keySet();
//        assertEquals(Status.success, status, "Status should be success");
//        assertTrue(actualDestinations.contains(b0), "Destination should be assigned");
//    }
//
//    @Test
//    void testRemoveDestination() throws Exception {
//        Delivery delivery = deliveryManager.createNewDelivery();
//
//        Branch b0 = BranchController.getInstance(new BranchRepository()).findBranchById(0);
//        deliveryManager.addDestination(delivery.getDeliveryID(), 0);
//        System.out.println(delivery.getDestinations().keySet().toString());
//
//        Status status = deliveryManager.canRemoveDestination(delivery.getDeliveryID(), 0);
//        assertEquals(Status.success, status, "Status should be success");
//
//        Status status1 = deliveryManager.removeDestination(delivery.getDeliveryID(), 0);
//        assertEquals(Status.success, status1, "Status should be success");
//
//        Set<Branch> actualDestinations = delivery.getDestinations().keySet();
//        System.out.println(actualDestinations.toString());
//        assertTrue(!actualDestinations.contains(b0), "destination should be removed correctly");
//    }
//
//    @Test
//    void testSetTruckOverLoaded() throws Exception {
//        Delivery delivery = deliveryManager.createNewDelivery();
//        deliveryManager.addDestination(delivery.getDeliveryID(), 0);
//        deliveryManager.addItemToDestination(delivery.getDeliveryID(), 0, "banana", 10000, 1);
//        Status status = deliveryManager.canSetTruckForDelivery(delivery.getDeliveryID(), "TRUCK1");
//        assertEquals(Status.overWeight, status, "Truck should be over weight");
//    }
//
//    @Test
//    void testSendRequirements() throws Exception {
//        Delivery delivery = deliveryManager.createNewDelivery();
//        deliveryManager.setDeliveryTimes(delivery.getDeliveryID(), 1, "10:00", "11:00");
//        deliveryManager.setSourceForDelivery(delivery.getDeliveryID(), 0);
//        deliveryManager.addDestination(delivery.getDeliveryID(), 1);
//        deliveryManager.setTruckForDelivery(delivery.getDeliveryID(), "TRUCK1");
//        deliveryManager.closeDelivery(delivery.getDeliveryID());
//        assertEquals(DeliveryStatus.locked, delivery.getStatus(), "Delivery should be locked");
//    }
//
//    @Test
//    void testAssignDriverFailure() throws Exception {
//
//        Delivery delivery = deliveryManager.createNewDelivery();
//        deliveryManager.setDeliveryTimes(delivery.getDeliveryID(), 1, "10:00", "11:00");
//        deliveryManager.setTruckForDelivery(delivery.getDeliveryID(), "TRUCK1");
//        deliveryManager.setSourceForDelivery(delivery.getDeliveryID(), 0);
//        deliveryManager.addDestination(delivery.getDeliveryID(), 1);
//        deliveryManager.closeDelivery(delivery.getDeliveryID());
//        ShiftController shiftController = ShiftController.getInstance();
//        deliveryManager.assignDriverForDelivery(delivery.getDeliveryID());
//
//
//        Delivery delivery2 = deliveryManager.createNewDelivery();
//        deliveryManager.setDeliveryTimes(delivery2.getDeliveryID(), 1, "10:00", "11:00");
//        deliveryManager.setTruckForDelivery(delivery2.getDeliveryID(), "TRUCK4");
//        deliveryManager.setSourceForDelivery(delivery2.getDeliveryID(), 0);
//        deliveryManager.addDestination(delivery2.getDeliveryID(), 1);
//        deliveryManager.closeDelivery(delivery2.getDeliveryID());
////        shiftController.pickEmployee("0", "0", "Driver_A", "e_1_b1_Driver_A");
//        assertEquals(Status.failure, deliveryManager.assignDriverForDelivery(delivery2.getDeliveryID()), "Assignment should fail");
//        assertNull(delivery2.getDriver(), "Driver should not be null");
//    }
//
//    @Test
//    void testDispatchDelivery() throws Exception {
//        Delivery delivery = deliveryManager.createNewDelivery();
//        Branch source = new Branch(11, "NYC", 1, "1", "N");
//        Branch destination = new Branch(12, "NYC", 1, "1", "N");
//        Item item = new Item("banana", 1, 1);
//        Truck truck = new Truck("AAA", 100, 1000, "A");
//
//        delivery.setSource(source);
//        delivery.addDestination(destination);
//        delivery.setTruck(truck);
//        delivery.setDriver("driver");
//        delivery.setStatus(DeliveryStatus.assignedDriver);
//        assertEquals(Status.success, deliveryManager.canBeDispatchDelivery(delivery.getDeliveryID()) );
//    }


}
