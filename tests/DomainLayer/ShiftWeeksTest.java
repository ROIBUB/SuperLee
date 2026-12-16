package DomainLayer;

import support.DatabaseTest;
import org.springframework.beans.factory.annotation.Autowired;

import DomainLayer.repository.BranchRepository;
import DomainLayer.repository.DeliveryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import support.DatabaseExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Working with shifts on the real current date. */
@DatabaseTest
class ShiftWeeksTest {

    @Autowired
    private ShiftController shiftController;
    @Autowired
    private ShiftRepository shiftRepository;
    @Autowired
    private BranchRepository branchRepository;
    @Autowired
    private DeliveryRepository deliveryRepository;

    private final LocalDate weekStart = Shift.currentWeekStart();
    private final int todayMorningShift = LocalDate.now().getDayOfWeek().getValue() % 7 * 2;

    private int count(String table, int branchId, LocalDate week) {
        return DatabaseExtension.jdbc().queryForObject(
                "SELECT COUNT(*) FROM employees." + table + " WHERE branch_id = ? AND week_start = ?", Integer.class, branchId, week);
    }

    /** Moves the whole schedule into the past, as happens when the system is not used for a while. */
    private void ageScheduleByWeeks(int weeks) {
        JdbcTemplate jdbc = DatabaseExtension.jdbc();
        jdbc.update("DELETE FROM employees.employee_availability");
        jdbc.update("DELETE FROM employees.shift_requirements");
        jdbc.update("DELETE FROM employees.assigned_employees");
        jdbc.update("UPDATE employees.shifts SET week_start = week_start - ?, date = date - ?", weeks * 7, weeks * 7);
    }

    @Test
    void currentWeekStartsOnTheLastSunday() {
        assertEquals(DayOfWeek.SUNDAY, weekStart.getDayOfWeek());
        assertFalse(weekStart.isAfter(LocalDate.now()));
        assertTrue(weekStart.plusDays(7).isAfter(LocalDate.now()));
    }

    @Test
    void missingWeeksAreCreatedOnStartup() {
        ageScheduleByWeeks(10);
        assertEquals(0, count("shifts", 0, weekStart));

        shiftController.createMissingWeeks();

        for (int branchId = 0; branchId <= 1; branchId++) {
            assertEquals(14, count("shifts", branchId, weekStart));
            assertEquals(14, count("shifts", branchId, weekStart.plusWeeks(1)));
        }
        assertEquals(LocalDate.now(), shiftController.getShift(0, todayMorningShift).getDate());
    }

    @Test
    void existingShiftsAndTheirEmployeesAreKept() {
        int assigned = count("assigned_employees", 0, weekStart);
        assertTrue(assigned > 0);

        shiftController.createMissingWeeks();
        shiftController.createMissingWeeks();

        assertEquals(14, count("shifts", 0, weekStart));
        assertEquals(assigned, count("assigned_employees", 0, weekStart));
    }

    @Test
    void newBranchGetsTheCurrentAndTheNextWeek() {
        shiftController.addBranch("Haifa", 3, "04-0000000", "Branch 2 Contact");

        assertEquals(14, count("shifts", 2, weekStart));
        assertEquals(14, count("shifts", 2, weekStart.plusWeeks(1)));
    }

    @Test
    void advancingTheWeekTwiceDoesNotFail() {
        shiftController.setAsCurrentWeek("0");
        shiftController.setAsCurrentWeek("0");

        assertEquals(14, count("shifts", 0, weekStart.plusWeeks(2)));
    }

    @Test
    void requirementIsSavedForTheWeekBeingPlanned() {
        shiftController.changeRequirement("0", "3", "Cashier", "4");

        assertEquals(4, DatabaseExtension.jdbc().queryForObject(
                "SELECT required_amount FROM employees.shift_requirements WHERE branch_id = 0 AND shift_id = 3 AND role = 'Cashier' AND week_start = ?",
                Integer.class, weekStart.plusWeeks(1)));
    }

    @Test
    void savingAShiftKeepsEmployeesBeyondTheRequiredNumber() {
        JdbcTemplate jdbc = DatabaseExtension.jdbc();
        int assigned = count("assigned_employees", 0, weekStart);
        jdbc.update("UPDATE employees.shift_requirements SET required_amount = 0 WHERE branch_id = 0 AND week_start = ?", weekStart);

        for (int shiftId = 0; shiftId < 14; shiftId++) {
            shiftRepository.updateShift(shiftRepository.findById(0, weekStart, shiftId));
        }

        assertEquals(assigned, count("assigned_employees", 0, weekStart));
    }

    @Test
    void theDemoHasADriverInEveryMorningShiftOfTheCurrentWeek() {
        assertEquals(14, DatabaseExtension.jdbc().queryForObject("""
                SELECT COUNT(DISTINCT (branch_id, shift_id)) FROM employees.assigned_employees
                WHERE role = 'Driver_A' AND week_start = ? AND shift_id % 2 = 0""", Integer.class, weekStart));
    }

    @Test
    void branchListKeepsEmployeesOfDifferentBranchesApart() {
        JdbcTemplate jdbc = DatabaseExtension.jdbc();
        jdbc.update("DELETE FROM employees.assigned_employees WHERE branch_id = 1");

        Branch branch1 = branchRepository.getAllBranches().stream().filter(b -> b.getBranchID() == 1).findFirst().orElseThrow();

        assertTrue(branch1.getCurrentWeekShifts()[todayMorningShift].getEmployyes().isEmpty());
    }

    @Test
    void driverBookedLastWeekIsAvailableAgainThisWeek() throws Exception {
        List<String> drivers = deliveryRepository.getAvailableDrivers(0, weekStart, todayMorningShift);
        assertTrue(deliveryRepository.bookDriver(0, weekStart, todayMorningShift, drivers.get(0)));
        assertFalse(deliveryRepository.getAvailableDrivers(0, weekStart, todayMorningShift).contains(drivers.get(0)));

        DatabaseExtension.jdbc().update("UPDATE deliveries.driver_assignments SET week_start = week_start - 7");

        assertTrue(deliveryRepository.getAvailableDrivers(0, weekStart, todayMorningShift).contains(drivers.get(0)));
    }
}
