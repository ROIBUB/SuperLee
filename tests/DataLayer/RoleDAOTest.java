package DataLayer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import support.DatabaseExtension;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(DatabaseExtension.class)
class RoleDAOTest {

    private final RoleDAO dao = new RoleDAO();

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
