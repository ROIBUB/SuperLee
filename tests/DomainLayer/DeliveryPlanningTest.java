package DomainLayer;

import DataLayer.BranchContext;
import DomainLayer.DeliveryManager.OrderKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import support.DatabaseExtension;
import support.DatabaseTest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

/** Planning a delivery in one step. Order 2 of branch 0 belongs to supplier 5 and waits for a delivery. */
@DatabaseTest
class DeliveryPlanningTest {
    private static final OrderKey ORDER = new OrderKey(0, 2);
    private static final String DRIVER_A = "e_1_b0_Driver_A";

    @Autowired
    private DeliveryManager deliveryManager;
    @Autowired
    private EmployeeController employeeController;

    private final JdbcTemplate jdbc = DatabaseExtension.jdbc();
    private final LocalDate today = LocalDate.now();
    private final int morning = today.getDayOfWeek().getValue() % 7 * 2;

    @BeforeEach
    void everySupplierDeliversToday() {
        jdbc.update("UPDATE deliveries.delivery_requests SET suppliers_supply_days = 'SUNDAY,MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY'");
        for (String driver : List.of(DRIVER_A, "e_2_b0_Driver_A", "e_1_b0_Driver_B", "e_1_b0_Driver_C")) {
            jdbc.update("""
                    INSERT INTO employees.assigned_employees (branch_id, week_start, shift_id, username, role, start_time, end_time)
                    VALUES (0, ?, ?, ?, 'Driver', '08:00', '15:00') ON CONFLICT DO NOTHING""", Shift.currentWeekStart(), morning, driver);
        }
    }

    private int plan(String truck, String driver, OrderKey... orders) throws Exception {
        return deliveryManager.planDelivery(0, today, Shift.shiftType.morning, List.of(orders), truck, driver);
    }

    private String requestStatus(OrderKey order) {
        return jdbc.queryForObject("SELECT status FROM deliveries.delivery_requests WHERE branch_id = ? AND order_id = ?",
                String.class, order.branchId(), order.orderId());
    }

    private void assertRejected(BusinessException.Kind kind, String truck, String driver, OrderKey... orders) {
        BusinessException e = assertThrows(BusinessException.class, () -> plan(truck, driver, orders));
        assertEquals(kind, e.getKind(), e.getMessage());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM deliveries.deliveries WHERE delivery_date = CURRENT_DATE AND driver_id = ?", Integer.class, driver),
                "a rejected plan must leave nothing behind");
    }

    @Test
    void aPlannedDeliveryBooksItsOrdersTruckAndDriver() throws Exception {
        Delivery delivery = deliveryManager.getDeliveryById(plan("TRUCK1", DRIVER_A, ORDER));

        assertEquals(DeliveryStatus.assignedDriver, delivery.getStatus());
        assertEquals(morning, delivery.getShiftID());
        assertEquals("ASSIGNED", requestStatus(ORDER));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM deliveries.truck_schedule WHERE license_plate = 'TRUCK1' AND status = 'Assigned'", Integer.class));
    }

    @Test
    void theDriverNeedsExactlyTheLicenceOfTheTruck() {
        assertEquals(Set.of(LicenseType.B), employeeController.getLicenses("e_1_b0_Driver_B"));
        assertRejected(BusinessException.Kind.RULE_VIOLATION, "TRUCK1", "e_1_b0_Driver_B", ORDER);
        // TRUCK3 requires C1, which the licence A does not include
        assertRejected(BusinessException.Kind.RULE_VIOLATION, "TRUCK3", DRIVER_A, ORDER);
        assertEquals("WAIT", requestStatus(ORDER));
    }

    @Test
    void aDriverWithTheLicenceC1MayDriveAHeavyTruck() throws Exception {
        assertTrue(plan("TRUCK3", "e_1_b0_Driver_C", ORDER) > 0);
    }

    @Test
    void onlyDriversOfTheShiftCanBeChosen() {
        assertRejected(BusinessException.Kind.RULE_VIOLATION, "TRUCK1", "e_1_b1_Driver_A", ORDER);
    }

    @Test
    void aTruckOrDriverCannotBeBookedTwiceInAShift() throws Exception {
        plan("TRUCK1", DRIVER_A, ORDER);
        OrderKey other = new OrderKey(0, 9);

        BusinessException truck = assertThrows(BusinessException.class, () -> plan("TRUCK1", "e_2_b0_Driver_A", other));
        assertEquals(BusinessException.Kind.CONFLICT, truck.getKind());
        BusinessException driver = assertThrows(BusinessException.class, () -> plan("TRUCK2", DRIVER_A, other));
        assertEquals(BusinessException.Kind.CONFLICT, driver.getKind());
        assertEquals("WAIT", requestStatus(other));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM deliveries.truck_schedule WHERE license_plate = 'TRUCK2'", Integer.class));
    }

    @Test
    void twoManagersCannotBookTheSameTruckAtTheSameTime() throws Exception {
        Callable<Boolean> first = () -> succeeds(() -> plan("TRUCK1", DRIVER_A, ORDER));
        Callable<Boolean> second = () -> succeeds(() -> plan("TRUCK1", "e_2_b0_Driver_A", new OrderKey(0, 9)));
        var pool = Executors.newFixedThreadPool(2);
        List<Boolean> results = new ArrayList<>();
        for (Future<Boolean> result : pool.invokeAll(List.of(first, second))) results.add(result.get());
        pool.shutdown();

        assertEquals(1, results.stream().filter(success -> success).count());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM deliveries.deliveries WHERE truck_license = 'TRUCK1' AND delivery_date = CURRENT_DATE", Integer.class));
    }

    private boolean succeeds(Callable<?> work) {
        BranchContext.set(0);
        try {
            work.call();
            return true;
        } catch (BusinessException e) {
            return false;
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void ordersThatAreTooHeavyAreRejected() {
        jdbc.update("UPDATE deliveries.delivery_requests SET total_weight = 7000 WHERE branch_id = 0 AND order_id = 2");
        assertRejected(BusinessException.Kind.RULE_VIOLATION, "TRUCK1", DRIVER_A, ORDER);
    }

    @Test
    void ordersAreCheckedAgainstTheSupplyDaysAndTheSourceBranch() {
        assertRejected(BusinessException.Kind.RULE_VIOLATION, "TRUCK1", DRIVER_A, new OrderKey(1, 9));
        jdbc.update("UPDATE deliveries.delivery_requests SET order_date = CURRENT_DATE + 1 WHERE branch_id = 0 AND order_id = 2");
        assertRejected(BusinessException.Kind.RULE_VIOLATION, "TRUCK1", DRIVER_A, ORDER);
    }

    @Test
    void theDateMustBeInTheCurrentOrTheNextWeek() {
        for (LocalDate date : List.of(today.minusDays(1), Shift.currentWeekStart().plusDays(14))) {
            assertThrows(BusinessException.class, () -> deliveryManager.planDelivery(0, date, Shift.shiftType.morning, List.of(ORDER), "TRUCK1", DRIVER_A));
        }
    }

    @Test
    void cancellingReleasesEverythingAndADepartedDeliveryCannotBeCancelled() throws Exception {
        int cancelled = plan("TRUCK1", DRIVER_A, ORDER);
        deliveryManager.cancelDelivery(cancelled);
        assertEquals("WAIT", requestStatus(ORDER));

        int second = plan("TRUCK1", DRIVER_A, ORDER); // truck, driver and order are free again
        deliveryManager.dispatchDelivery(second);
        assertThrows(BusinessException.class, () -> deliveryManager.cancelDelivery(second));
    }
}
