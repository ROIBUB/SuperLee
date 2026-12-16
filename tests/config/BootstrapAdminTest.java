package config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import support.DatabaseExtension;
import support.DatabaseTest;

import static org.junit.jupiter.api.Assertions.*;

@DatabaseTest
class BootstrapAdminTest {
    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate application;

    private final JdbcTemplate jdbc = DatabaseExtension.jdbc();

    private int employees() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM employees.employees", Integer.class);
    }

    @Test
    void anExistingInstallationGetsNoAdministrator() {
        int before = employees();
        new BootstrapAdmin(application, "root", "a-long-password", "City").createIfNobodyExists();
        assertEquals(before, employees());
    }

    @Test
    void anEmptyInstallationGetsOneAdministratorWithAHashedPassword() {
        jdbc.execute("TRUNCATE employees.employees, employees.branches CASCADE");

        assertThrows(IllegalStateException.class, () -> new BootstrapAdmin(application, "root", "short", "City").createIfNobodyExists());
        new BootstrapAdmin(application, "root", "a-long-password", "City").createIfNobodyExists();

        assertEquals(1, employees());
        assertTrue(jdbc.queryForObject("SELECT password FROM employees.employees", String.class).startsWith("$2"));
    }
}
