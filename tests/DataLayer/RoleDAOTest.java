package DataLayer;

import support.DatabaseTest;
import org.springframework.beans.factory.annotation.Autowired;

import org.junit.jupiter.api.Test;
import support.DatabaseExtension;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@DatabaseTest
class RoleDAOTest {

    @Autowired
    private RoleDAO dao;

    @Test
    void addAssignRemoveAndDeleteRole() throws SQLException {
        String testRole = "TestRole";
        String testUser = "e_1_b0_ShiftManager";

        dao.addRole(testRole);
        assertTrue(dao.getAllRoles().roles().contains(testRole));

        dao.assignRoleToEmployee(testUser, testRole);
        assertTrue(dao.getRolesForEmployee(testUser).roles().contains(testRole));

        dao.removeRoleFromEmployee(testUser, testRole);
        assertFalse(dao.getRolesForEmployee(testUser).roles().contains(testRole));

        dao.deleteRole(testRole);
        assertFalse(dao.getAllRoles().roles().contains(testRole));
    }
}
