package config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import support.DatabaseExtension;
import support.DatabaseTest;

import static org.junit.jupiter.api.Assertions.*;

/** The reset of the demo, with the realistic demo data. */
@DatabaseTest
@TestPropertySource(properties = {"superlee.demo.load-data=true", "superlee.demo.showcase=true"})
class DemoResetTest {
    @Autowired
    private DemoDataLoader loader;

    private final JdbcTemplate jdbc = DatabaseExtension.jdbc();

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }

    @Test
    void theResetRestoresTheDemoData() {
        // The extension loaded the data with these settings before the test
        int employees = count("SELECT COUNT(*) FROM employees.employees");
        assertEquals(1, count("SELECT COUNT(*) FROM employees.employees WHERE username = 'maya.cohen' AND full_name = 'Maya Cohen'"));
        jdbc.update("DELETE FROM operations.activity_log");
        jdbc.update("UPDATE employees.branches SET city = 'Changed' WHERE branch_id = 0");

        loader.reset();

        assertEquals(employees, count("SELECT COUNT(*) FROM employees.employees"));
        assertEquals(0, count("SELECT COUNT(*) FROM employees.branches WHERE city = 'Changed'"));
        assertTrue(count("SELECT COUNT(*) FROM operations.activity_log") > 0);
    }

    @Autowired
    private DomainLayer.ShiftController shiftController;

    // A server that scales to zero is not running at the time of the schedule
    @Test
    void aMissedRestoreHappensAtStartupAndOnlyThen() {
        DemoReset daily = new DemoReset(loader, shiftController,
                new ServiceLayer.account.DemoProperties(true, true, false, "0 0 4 * * *", java.util.List.of()));
        jdbc.update("UPDATE employees.branches SET city = 'Changed' WHERE branch_id = 0");

        daily.restoreIfMissed(java.time.ZonedDateTime.now());
        assertEquals(1, count("SELECT COUNT(*) FROM employees.branches WHERE city = 'Changed'"));

        jdbc.update("UPDATE operations.demo_marker SET loaded_at = now() - interval '2 days'");
        daily.restoreIfMissed(java.time.ZonedDateTime.now());
        assertEquals(0, count("SELECT COUNT(*) FROM employees.branches WHERE city = 'Changed'"));
    }

    @Test
    void aDatabaseThatTheDemoDidNotCreateIsNeverDeleted() {
        jdbc.update("DELETE FROM operations.demo_marker");

        assertThrows(IllegalStateException.class, loader::reset);
        assertTrue(count("SELECT COUNT(*) FROM employees.employees") > 0);
    }
}
