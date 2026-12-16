package ApiLayer;

import DomainLayer.Shift;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import support.ApiTest;
import support.DatabaseExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** From a shortage to the new stock, only through the API. */
class BusinessFlowApiTest extends ApiTest {
    private final JdbcTemplate jdbc = DatabaseExtension.jdbc();
    private final LocalDate today = LocalDate.now();

    private String body(String path, String token) throws Exception {
        return mvc.perform(get(path, token)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private int stockOf(int productId, String token) throws Exception {
        return JsonPath.read(body("/products/" + productId, token), "$.product.total");
    }

    @Test
    void aShortageBecomesStockThroughOrderDeliveryAndReceipt() throws Exception {
        jdbc.update("UPDATE deliveries.delivery_requests SET suppliers_supply_days = 'SUNDAY,MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY'");
        for (String day : List.of("SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY")) {
            jdbc.update("INSERT INTO branch_0.supplier_supply_days SELECT supplier_id, ? FROM branch_0.suppliers ON CONFLICT DO NOTHING", day);
        }
        jdbc.update("""
                INSERT INTO employees.assigned_employees (branch_id, week_start, shift_id, username, role, start_time, end_time)
                VALUES (0, ?, ?, 'e_1_b0_Driver_A', 'Driver', '08:00', '15:00') ON CONFLICT DO NOTHING""",
                Shift.currentWeekStart(), today.getDayOfWeek().getValue() % 7 * 2);

        String manager = tokenOf("e_1_b0_StoreManager");
        String transport = tokenOf("DriverManager_0");

        int shortages = JsonPath.<List<?>>read(body("/inventory/shortages", manager), "$").size();
        assertTrue(shortages > 0);

        String created = mvc.perform(post("/orders/shortages", manager, "")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Integer> orderIds = JsonPath.read(created, "$.orderIds");
        assertFalse(orderIds.isEmpty());
        int orderId = orderIds.get(0);

        String order = body("/orders/" + orderId, manager);
        assertEquals("AWAITING_DELIVERY", JsonPath.read(order, "$.order.stage"));
        List<Map<String, Object>> lines = JsonPath.read(order, "$.lines");
        int productId = (int) lines.get(0).get("productId");
        int ordered = (int) lines.get(0).get("quantity");
        int before = stockOf(productId, manager);

        String receipt = "{\"lines\":[" + lines.stream()
                .map(line -> "{\"productId\":" + line.get("productId") + ",\"expiryDate\":\"" + today.plusDays(60) + "\"}")
                .collect(Collectors.joining(",")) + "]}";
        // Nothing has arrived yet
        mvc.perform(post("/orders/" + orderId + "/receipt", manager, receipt)).andExpect(status().isConflict());

        String plan = """
                {"sourceBranchId":0,"date":"%s","shift":"MORNING","orders":[{"branchId":0,"orderId":%d}],"truck":"TRUCK1","driver":"e_1_b0_Driver_A"}"""
                .formatted(today, orderId);
        String planned = mvc.perform(post("/deliveries", transport, plan)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int delivery = JsonPath.read(planned, "$.id");
        // The same truck and driver cannot be booked twice
        mvc.perform(post("/deliveries", transport, plan)).andExpect(status().isConflict());

        mvc.perform(post("/deliveries/" + delivery + "/completion", transport, "")).andExpect(status().isConflict());
        mvc.perform(post("/deliveries/" + delivery + "/dispatch", transport, "")).andExpect(status().isOk())
                .andExpect(jsonPath("$.delivery.status").value("IN_TRANSIT"));
        mvc.perform(post("/deliveries/" + delivery + "/arrivals", transport, "{\"branchId\":0}")).andExpect(status().isOk());

        String notifications = body("/notifications", manager);
        assertTrue(notifications.contains("\"ORDER_ARRIVED\""));

        mvc.perform(post("/orders/" + orderId + "/receipt", manager, receipt)).andExpect(status().isOk())
                .andExpect(jsonPath("$.order.stage").value("RECEIVED"));
        mvc.perform(post("/orders/" + orderId + "/receipt", manager, receipt)).andExpect(status().isConflict());
        assertEquals(before + ordered, stockOf(productId, manager));

        mvc.perform(post("/deliveries/" + delivery + "/completion", transport, "")).andExpect(status().isOk())
                .andExpect(jsonPath("$.delivery.status").value("COMPLETED"));
        assertTrue(body("/dashboard", manager).contains("Received order " + orderId));
    }

    @Test
    void aRejectedOrderLeavesNothingBehind() throws Exception {
        String manager = tokenOf("e_1_b0_StoreManager");
        int orders = jdbc.queryForObject("SELECT COUNT(*) FROM branch_0.supply_orders", Integer.class);

        // Supplier 1 supplies product 1 but not product 9
        mvc.perform(post("/orders", manager, "{\"supplierId\":1,\"lines\":[{\"productId\":1,\"quantity\":2},{\"productId\":9,\"quantity\":2}]}"))
                .andExpect(status().isUnprocessableContent());

        assertEquals(orders, jdbc.queryForObject("SELECT COUNT(*) FROM branch_0.supply_orders", Integer.class));
    }

    @Test
    void eachBranchSeesOnlyItsOwnStock() throws Exception {
        String other = tokenOf("e_1_b1_StoreManager");
        jdbc.update("UPDATE branch_0.products SET product_name = 'Only in branch zero' WHERE id = 1");

        assertFalse(body("/products?size=200", other).contains("Only in branch zero"));
        assertTrue(body("/products?size=200", tokenOf("e_1_b0_Cashier")).contains("Only in branch zero"));
    }

    @Test
    void aSaleTakesUnitsFromTheStoreOnly() throws Exception {
        String cashier = tokenOf("e_1_b0_Cashier");
        int before = stockOf(1, cashier);

        mvc.perform(post("/inventory/sales", cashier, "{\"lines\":[{\"productId\":1,\"quantity\":1}]}")).andExpect(status().isCreated());
        mvc.perform(post("/inventory/sales", cashier, "{\"lines\":[{\"productId\":1,\"quantity\":9999}]}")).andExpect(status().isConflict());

        assertEquals(before - 1, stockOf(1, cashier));
    }
}
