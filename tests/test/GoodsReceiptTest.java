package test;

import ServiceLayer.OrderService;
import config.DatabaseConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ContextConfiguration;
import support.DatabaseExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

/** An order enters the stock exactly once. */
@ExtendWith(DatabaseExtension.class)
@SpringBootTest
@ContextConfiguration(classes = DatabaseConfig.class)
class GoodsReceiptTest {

    private static final int ORDER = 1; // 3 products, 30 items

    @Autowired
    private OrderService orderService;

    @BeforeEach
    void orderHasArrived() {
        DatabaseExtension.jdbc().update("UPDATE deliveries.delivery_requests SET status = 'ARRIVED' WHERE branch_id = 0 AND order_id = ?", ORDER);
    }

    private List<LocalDate> expiryDates(int count) {
        return Collections.nCopies(count, LocalDate.now().plusMonths(6));
    }

    private int itemsInStock() {
        return DatabaseExtension.jdbc().queryForObject("SELECT COUNT(*) FROM branch_0.items", Integer.class);
    }

    private String orderStatus() {
        return DatabaseExtension.jdbc().queryForObject(
                "SELECT order_status FROM branch_0.supply_orders WHERE order_id = ?", String.class, ORDER);
    }

    @Test
    void aSecondReceiptIsRejectedAndDoesNotChangeTheStock() {
        int before = itemsInStock();

        assertEquals(3, orderService.reportSupplyArrivalWithItems(ORDER, expiryDates(3), 0).size());
        assertTrue(orderService.reportSupplyArrivalWithItems(ORDER, expiryDates(3), 0).isEmpty());

        assertEquals(before + 30, itemsInStock());
        assertEquals("Received", orderStatus());
    }

    @Test
    void twoSimultaneousReceiptsAddTheGoodsOnce() throws Exception {
        int before = itemsInStock();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<Boolean> receive = () -> !orderService.reportSupplyArrivalWithItems(ORDER, expiryDates(3), 0).isEmpty();

        List<Future<Boolean>> results = pool.invokeAll(List.of(receive, receive));
        pool.shutdown();

        assertNotEquals(results.get(0).get(), results.get(1).get(), "exactly one receipt should succeed");
        assertEquals(before + 30, itemsInStock());
    }

    @Test
    void aReceiptThatFailsInTheMiddleChangesNothing() {
        int before = itemsInStock();
        List<LocalDate> missingLastDate = new java.util.ArrayList<>(expiryDates(3));
        missingLastDate.set(2, null);

        assertThrows(RuntimeException.class, () -> orderService.reportSupplyArrivalWithItems(ORDER, missingLastDate, 0));

        assertEquals(before, itemsInStock());
        assertEquals("Ordered", orderStatus());
    }

    @Test
    void theNumberOfExpiryDatesMustMatchTheOrder() {
        assertThrows(IllegalArgumentException.class, () -> orderService.reportSupplyArrivalWithItems(ORDER, expiryDates(2), 0));
        assertEquals("Ordered", orderStatus());
    }
}
