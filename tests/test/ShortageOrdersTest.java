package test;

import DomainLayer.inventoryDomain.manager.OrderManager;
import config.DatabaseConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import support.DatabaseExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(DatabaseExtension.class)
@SpringBootTest
@ContextConfiguration(classes = DatabaseConfig.class)
class ShortageOrdersTest {

    @Autowired
    private OrderManager orderManager;

    private int count(String sql) {
        return DatabaseExtension.jdbc().queryForObject(sql, Integer.class);
    }

    @Test
    void everyShortageIsOrderedOnceWithOneDeliveryRequestPerOrder() {
        int requestsBefore = count("SELECT COUNT(*) FROM deliveries.delivery_requests WHERE branch_id = 0");

        Map<Integer, String> created = orderManager.generateShortageOrders(0);

        assertFalse(created.isEmpty());
        assertEquals(requestsBefore + created.size(),
                count("SELECT COUNT(*) FROM deliveries.delivery_requests WHERE branch_id = 0"));
        for (int orderId : created.keySet()) {
            assertEquals("Ordered", DatabaseExtension.jdbc().queryForObject(
                    "SELECT order_status FROM branch_0.supply_orders WHERE order_id = ?", String.class, orderId));
        }
    }

    @Test
    void productsOfTheSameSupplierShareOneOrderWithTheFullWeight() {
        Map<Integer, String> created = orderManager.generateShortageOrders(0);

        JdbcTemplate jdbc = DatabaseExtension.jdbc();
        int suppliers = 0, lines = 0;
        for (int orderId : created.keySet()) {
            suppliers++;
            lines += jdbc.queryForObject("SELECT COUNT(*) FROM branch_0.supply_order_lines WHERE order_id = ?", Integer.class, orderId);
            double expected = jdbc.queryForObject("""
                    SELECT SUM(l.quantity * p.unit_weight) FROM branch_0.supply_order_lines l
                    JOIN branch_0.products p ON p.id = l.product_id WHERE l.order_id = ?""", Double.class, orderId);
            assertEquals(expected, jdbc.queryForObject(
                    "SELECT total_weight FROM deliveries.delivery_requests WHERE branch_id = 0 AND order_id = ?", Double.class, orderId), 0.001);
        }
        assertTrue(lines > suppliers, "the demo data should have a supplier with several missing products");
        assertEquals(created.size(), jdbc.queryForObject(
                "SELECT COUNT(DISTINCT supplier_id) FROM branch_0.supply_orders WHERE order_id >= ?", Integer.class,
                created.keySet().stream().min(Integer::compare).orElseThrow()));
    }

    @Test
    void runningTwiceDoesNotOrderTheSameProductsAgain() {
        assertFalse(orderManager.generateShortageOrders(0).isEmpty());
        assertTrue(orderManager.generateShortageOrders(0).isEmpty());
    }

    @Test
    void anOpenOrderLeftByAnInterruptedRunIsCompleted() {
        Map<Integer, String> created = orderManager.generateShortageOrders(0);
        int orderId = created.keySet().iterator().next();
        DatabaseExtension.jdbc().update("DELETE FROM deliveries.delivery_requests WHERE branch_id = 0 AND order_id = ?", orderId);
        DatabaseExtension.jdbc().update("UPDATE branch_0.supply_orders SET order_status = 'Open' WHERE order_id = ?", orderId);

        assertEquals(java.util.Set.of(orderId), orderManager.generateShortageOrders(0).keySet());
    }
}
