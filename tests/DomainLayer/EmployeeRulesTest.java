package DomainLayer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import support.DatabaseExtension;
import support.DatabaseTest;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DatabaseTest
class EmployeeRulesTest {
    private static final String EMPLOYEE = "e_1_b0_Cashier";

    @Autowired
    private EmployeeController controller;

    @Test
    void passwordsAreStoredOnlyAsHashes() {
        controller.hireEmployee("0", "new_cashier", "IL-TEST", "Cashier", "Secret-123", 40);

        String stored = DatabaseExtension.jdbc().queryForObject("SELECT password FROM employees.employees WHERE username = 'new_cashier'", String.class);
        assertTrue(stored.startsWith("$2"));
        assertFalse(stored.contains("Secret"));
        controller.login("new_cashier", "Secret-123");
        assertThrows(BusinessException.class, () -> controller.login("new_cashier", "wrong"));
        assertThrows(DataIntegrityViolationException.class, () -> DatabaseExtension.jdbc().update(
                "UPDATE employees.employees SET password = 'plain' WHERE username = 'new_cashier'"));
    }

    @Test
    void changingThePasswordNeedsTheCurrentOne() {
        assertThrows(BusinessException.class, () -> controller.changePassword(EMPLOYEE, "wrong", "Another-123"));
        controller.changePassword(EMPLOYEE, EMPLOYEE, "Another-123");
        controller.login(EMPLOYEE, "Another-123");
    }

    @Test
    void aDismissedEmployeeCannotLogIn() {
        controller.fireEmployee(EMPLOYEE);
        assertThrows(BusinessException.class, () -> controller.login(EMPLOYEE, EMPLOYEE));
    }

    @Test
    void licencesBelongToDriversOnly() {
        assertThrows(BusinessException.class, () -> controller.setLicenses(EMPLOYEE, List.of(LicenseType.A)));

        controller.addRoleToEmployee(EMPLOYEE, Role.DRIVER);
        controller.setLicenses(EMPLOYEE, List.of(LicenseType.A, LicenseType.C1));
        assertEquals(Set.of(LicenseType.A, LicenseType.C1), controller.getLicenses(EMPLOYEE));

        controller.removeRoleFromEmployee(EMPLOYEE, Role.DRIVER);
        assertTrue(controller.getLicenses(EMPLOYEE).isEmpty());
    }

    @Test
    void theSalaryCannotBeBelowTheMinimum() {
        assertThrows(BusinessException.class, () -> controller.changeEmployeeHourly(EMPLOYEE, "33"));
    }

    @Test
    void aNewRoleIsSaved() {
        controller.createRole("Butcher");
        assertTrue(DatabaseExtension.jdbc().queryForList("SELECT role_name FROM employees.roles", String.class).contains("Butcher"));
        assertThrows(BusinessException.class, () -> controller.createRole("Butcher"));
    }
}
