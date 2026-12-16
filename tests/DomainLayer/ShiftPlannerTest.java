package DomainLayer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import support.DatabaseExtension;
import support.DatabaseTest;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

/** Staffing the shifts of next week. The demo data only has drivers in that week, so the tests staff cashiers. */
@DatabaseTest
class ShiftPlannerTest {
    private static final String CASHIER = "e_1_b0_Cashier";

    @Autowired
    private ShiftPlanner planner;
    @Autowired
    private EmployeeController employeeController;

    private final LocalDate nextWeek = Shift.currentWeekStart().plusWeeks(1);

    private int assigned(int shift) {
        return DatabaseExtension.jdbc().queryForObject(
                "SELECT COUNT(*) FROM employees.assigned_employees WHERE branch_id = 0 AND week_start = ? AND shift_id = ? AND role = 'Cashier'", Integer.class, nextWeek, shift);
    }

    @Test
    void anEmployeeIsAssignedOnceAndOnlyToAnOpenPosition() {
        planner.setRequirement(0, nextWeek, 0, "Cashier", 1);
        planner.assign(0, nextWeek, 0, CASHIER, "Cashier");
        assertEquals(1, assigned(0));

        assertThrows(BusinessException.class, () -> planner.assign(0, nextWeek, 0, CASHIER, "Cashier"));
        assertThrows(BusinessException.class, () -> planner.assign(0, nextWeek, 0, "e_2_b0_Cashier", "Cashier"));
        assertEquals(1, assigned(0));
    }

    @Test
    void roleBranchAndEmploymentAreChecked() {
        assertThrows(BusinessException.class, () -> planner.assign(0, nextWeek, 0, CASHIER, "StoreManager"));
        assertThrows(BusinessException.class, () -> planner.assign(0, nextWeek, 0, "e_1_b1_Cashier", "Cashier"));
        employeeController.fireEmployee(CASHIER);
        assertThrows(BusinessException.class, () -> planner.assign(0, nextWeek, 0, CASHIER, "Cashier"));
    }

    @Test
    void theCurrentWeekCannotBeChanged() {
        assertThrows(BusinessException.class, () -> planner.unassign(0, Shift.currentWeekStart(), 0, CASHIER));
    }

    @Test
    void aFailedMoveLeavesTheEmployeeInTheFirstShift() {
        planner.assign(0, nextWeek, 0, CASHIER, "Cashier");
        planner.setRequirement(0, nextWeek, 1, "Cashier", 0);

        assertThrows(BusinessException.class, () -> planner.move(0, nextWeek, 0, 1, CASHIER));
        assertEquals(1, assigned(0));
        assertEquals(0, assigned(1));

        planner.move(0, nextWeek, 0, 2, CASHIER);
        assertEquals(0, assigned(0));
        assertEquals(1, assigned(2));
    }

    @Test
    void twoManagersCannotFillTheSamePosition() throws Exception {
        planner.setRequirement(0, nextWeek, 0, "Cashier", 1);
        Callable<Boolean> first = () -> assigns(CASHIER), second = () -> assigns("e_2_b0_Cashier");
        var pool = Executors.newFixedThreadPool(2);
        int successes = 0;
        for (Future<Boolean> result : pool.invokeAll(List.of(first, second))) if (result.get()) successes++;
        pool.shutdown();

        assertEquals(1, successes);
        assertEquals(1, assigned(0));
    }

    private boolean assigns(String username) {
        try {
            planner.assign(0, nextWeek, 0, username, "Cashier");
            return true;
        } catch (BusinessException e) {
            return false;
        }
    }

    @Test
    void anIncompleteWeekCannotBePublished() {
        BusinessException e = assertThrows(BusinessException.class, () -> planner.publish(0, nextWeek));
        assertTrue(e.getMessage().contains("has 0 of"), e.getMessage());
    }

    @Test
    void aCompleteWeekIsPublishedAndAChangeReturnsItToDraft() {
        DatabaseExtension.jdbc().update("DELETE FROM employees.assigned_employees WHERE branch_id = 0 AND week_start = ?", nextWeek);
        DatabaseExtension.jdbc().update("UPDATE employees.shift_requirements SET required_amount = 0 WHERE branch_id = 0 AND week_start = ?", nextWeek);
        planner.publish(0, nextWeek);
        assertEquals(14, published());

        planner.setRequirement(0, nextWeek, 0, "Cashier", 1);
        assertEquals(0, published());
    }

    private int published() {
        return DatabaseExtension.jdbc().queryForObject(
                "SELECT COUNT(*) FROM employees.shifts WHERE branch_id = 0 AND week_start = ? AND is_published", Integer.class, nextWeek);
    }
}
