package DataLayer;

import DomainLayer.ShiftController;
import DomainLayer.inventoryDomain.manager.InventoryManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import support.DatabaseExtension;
import support.DatabaseTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** A new branch gets its own stock tables, separate from the other branches. */
@DatabaseTest
class BranchSchemaTest {
    @Autowired
    private ShiftController shiftController;
    @Autowired
    private InventoryManager inventoryManager;

    private List<String> columns(String schema) {
        return DatabaseExtension.jdbc().queryForList("""
                SELECT table_name || '.' || column_name || ' ' || data_type || ' ' || is_nullable
                FROM information_schema.columns WHERE table_schema = ? ORDER BY 1""", String.class, schema);
    }

    @Test
    void theTablesOfANewBranchMatchTheExistingBranches() {
        int branch = shiftController.addBranch("Haifa", 3, "04-0000000", "Branch 2 Contact");

        assertEquals(2, branch);
        assertEquals(columns("branch_0"), columns("branch_2"));
    }

    @Test
    void theStockOfBranchesIsSeparate() {
        int branch = shiftController.addBranch("Haifa", 3, "04-0000000", "Branch 2 Contact");
        BranchContext.run(branch, () -> {
            assertTrue(inventoryManager.getShortages().isEmpty());
            inventoryManager.creatAndAddNewProduct("Tea", "Maker", "Drinks", 5, 10, "Hot", "Box", 0.1);
            assertEquals(1, inventoryManager.getShortages().size());
        });
        assertEquals(0, DatabaseExtension.jdbc().queryForObject("SELECT COUNT(*) FROM branch_0.products WHERE product_name = 'Tea'", Integer.class));
    }

    @Test
    void withoutABranchTheStockTablesAreNotReachable() {
        BranchContext.set(null);
        assertThrows(Exception.class, () -> inventoryManager.getShortages());
    }
}
