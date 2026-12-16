//package DomainLayer;
//
//import DataLayer.DatabaseConnector;
//import DomainLayer.*;
//import DTO.DeliveryDTO;
//import ServiceLayer.DeliveryService;
//import ServiceLayer.TruckService;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//
//import java.sql.SQLException;
//import java.time.LocalDate;
//import java.util.*;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//class DeliveryServiceTest {
//
//    private DeliveryService deliveryService;
//    private TruckService truckService;
//
//    @BeforeEach
//    void setUp() throws SQLException {
//        DatabaseConnector.initialize("config.properties");
//        deliveryService = new DeliveryService();
//        truckService = new TruckService();
//        deliveryService.restartSystem();
//        truckService.restartSystem();
//    }
//
//    @Test
//    void testAddDestination() throws Exception {
//        Delivery delivery = new Delivery();
//        deliveryService.addDestination(delivery.getDeliveryID(), 0);
//    }
//
//    @Test
//    void testRemoveDestination() throws Exception {
//        Delivery delivery = DeliveryManager.getInstance().createNewDelivery();
//
//        Branch b0 = BranchController.getInstance(new BranchRepository()).findBranchById(0);
//        DeliveryManager.getInstance().addDestination(delivery.getDeliveryID(), b0.getBranchID());
//        Status status = deliveryService.removeDestination(delivery.getDeliveryID(), b0.getBranchID() );
//        assertEquals(Status.success, status, "Status should be success");
//    }
//
//
//    @Test
//    void testSetTruckOverLoaded() throws Exception {
//        Delivery delivery = new Delivery();
//        deliveryService.addDestination(delivery.getDeliveryID(), 0);
//        deliveryService.addItemToDestination(delivery.getDeliveryID(), 0, "banana", 10000, 1);
//        assertNotEquals(Status.success, deliveryService.setTruckForDelivery(delivery.getDeliveryID(), "TRUCK1"));
//        assertNull(delivery.getTruck(), "Truck should not be set correctly");
//        TruckSchedule schedule = TruckManager.getInstance().getTruckSchedule("TRUCK1", 0);
//        assertNull(schedule, "Schedule should not be set correctly");
//    }
//
//
//}
