package ApiLayer;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import support.ApiTest;
import support.DatabaseExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What a visitor of the demo sees and can do, with the realistic demo data. */
@TestPropertySource(properties = {"superlee.demo.load-data=true", "superlee.demo.showcase=true", "superlee.demo.login-enabled=true"})
class DemoVisitorTest extends ApiTest {

    private String demo(String account) throws Exception {
        String body = mvc.perform(post("/auth/demo", null, "{\"account\":\"" + account + "\"}")).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private String body(String path, String token) throws Exception {
        return mvc.perform(get(path, token)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static int count(String sql) {
        return DatabaseExtension.jdbc().queryForObject(sql, Integer.class);
    }

    @Test
    void nobodyWorksInABranchThatIsNotTheirs() {
        assertEquals(0, count("""
                SELECT COUNT(*) FROM employees.assigned_employees a JOIN employees.employees e USING (username)
                WHERE e.branch_id <> a.branch_id"""));
    }

    // A manager may assign somebody who did not offer the shift, and the schedule keeps saying so
    @Test
    void assigningSomebodyWhoDidNotOfferTheShiftStaysVisible() throws Exception {
        String hr = demo("hr-manager");
        LocalDate today = LocalDate.now();
        String week = "/shifts/branches/0/weeks/" + today.plusDays(7 - today.getDayOfWeek().getValue() % 7);
        List<String> notOffered = JsonPath.read(body(week + "/10/candidates?role=Cashier", hr), "$[?(@.available == false && @.assigned == false)].username");
        String employee = notOffered.get(0);

        mvc.perform(post(week + "/10/employees", hr, "{\"username\":\"" + employee + "\",\"role\":\"Cashier\"}")).andExpect(status().is2xxSuccessful());

        List<Boolean> available = JsonPath.read(body(week, hr), "$.shifts[?(@.shiftId == 10)].employees[?(@.username == '" + employee + "')].available");
        assertEquals(List.of(false), available);
        mvc.perform(post(week + "/10/employees", hr, "{\"username\":\"" + employee + "\",\"role\":\"Cashier\"}")).andExpect(status().is4xxClientError());
    }

    @Test
    void theStaffOfThisWeekHadOfferedTheirShifts() {
        assertEquals(0, count("""
                SELECT COUNT(*) FROM employees.assigned_employees a
                WHERE a.week_start = CURRENT_DATE - EXTRACT(DOW FROM CURRENT_DATE)::integer AND NOT EXISTS
                    (SELECT 1 FROM employees.employee_availability v WHERE (v.username, v.week_start, v.shift_id) = (a.username, a.week_start, a.shift_id))"""));
    }

    @Test
    void aVisitorCannotBreakTheAccountsOfTheNextVisitor() throws Exception {
        String admin = demo("admin");
        String path = "/employees/maya.cohen";

        mvc.perform(put(path + "/name", admin, "{\"fullName\":\"Somebody Else\"}")).andExpect(status().isUnprocessableContent());
        mvc.perform(put(path + "/contract", admin, "{\"endDate\":\"" + LocalDate.now().plusDays(1) + "\"}")).andExpect(status().isUnprocessableContent());
        mvc.perform(post(path + "/roles", admin, "{\"role\":\"Cashier\"}")).andExpect(status().isUnprocessableContent());
        mvc.perform(post(path + "/dismissal", admin, "")).andExpect(status().isUnprocessableContent());

        demo("store-manager");
    }

    @Test
    void ordersOfTwoBranchesWithTheSameNumberStayApart() throws Exception {
        String admin = demo("admin");
        List<Integer> here = JsonPath.read(body("/deliveries/waiting-orders", admin), "$[?(@.branchId == 0)].orderId");
        List<Integer> there = JsonPath.read(body("/deliveries/waiting-orders", admin), "$[?(@.branchId == 1)].orderId");
        int number = here.stream().filter(there::contains).findFirst().orElseThrow();

        String delivery = plan(admin, number);
        mvc.perform(post("/deliveries/" + delivery + "/dispatch", admin, "")).andExpect(status().isOk());
        mvc.perform(post("/deliveries/" + delivery + "/arrivals", admin, "{\"branchId\":0}")).andExpect(status().isOk());

        String keeper = demo("store-keeper");
        List<Integer> products = JsonPath.read(body("/orders/" + number, keeper), "$.lines[*].productId");
        String lines = String.join(",", products.stream()
                .map(id -> "{\"productId\":" + id + ",\"expiryDate\":\"" + LocalDate.now().plusDays(60) + "\"}").toList());
        mvc.perform(post("/orders/" + number + "/receipt", keeper, "{\"lines\":[" + lines + "]}")).andExpect(status().isOk());

        assertEquals(1, count("SELECT COUNT(*) FROM branch_0.supply_orders WHERE order_id = " + number + " AND order_status = 'Received'"));
        assertEquals(1, count("SELECT COUNT(*) FROM branch_1.supply_orders WHERE order_id = " + number + " AND order_status = 'Ordered'"));
        assertEquals(1, count("SELECT COUNT(*) FROM deliveries.delivery_requests WHERE branch_id = 1 AND status <> 'ARRIVED' AND order_id = " + number));
    }

    /** Plans a delivery for the orders with this number in both branches, in the first shift with a free truck and driver. */
    private String plan(String admin, int number) throws Exception {
        for (int day = 0; day < 8; day++) {
            LocalDate date = LocalDate.now().plusDays(day);
            for (String shift : List.of("MORNING", "EVENING")) {
                String slot = "branchId=0&date=" + date + "&shift=" + shift;
                List<String> trucks = JsonPath.read(body("/deliveries/planning/trucks?" + slot, admin), "$[?(@.matchingDrivers > 0 && @.bookedBy == null)].licensePlate");
                if (trucks.isEmpty()) continue;
                List<String> drivers = JsonPath.read(body("/deliveries/planning/drivers?" + slot + "&truck=" + trucks.get(0), admin), "$[?(@.booked == false)].username");
                var response = mvc.perform(post("/deliveries", admin, """
                        {"sourceBranchId":0,"date":"%s","shift":"%s","truck":"%s","driver":"%s",
                         "orders":[{"branchId":0,"orderId":%d},{"branchId":1,"orderId":%d}]}"""
                        .formatted(date, shift, trucks.get(0), drivers.get(0), number, number))).andReturn().getResponse();
                if (response.getStatus() == 201) return String.valueOf((Object) JsonPath.read(response.getContentAsString(), "$.id"));
            }
        }
        return fail("No shift of the coming week can take the delivery");
    }

    @Test
    void notificationsNameTheirBranch() throws Exception {
        List<String> cities = JsonPath.read(body("/notifications", demo("admin")), "$[*].branchCity");
        assertTrue(cities.contains("Be'er Sheva"));
        assertTrue(cities.contains("Tel Aviv"));
    }

    @Test
    void theTrendRangeIsLimited() throws Exception {
        String admin = demo("admin");
        assertEquals(30, ((List<?>) JsonPath.read(body("/dashboard?trendDays=30", admin), "$.inventoryTrend")).size());
        mvc.perform(get("/dashboard?trendDays=5000", admin)).andExpect(status().isBadRequest());
    }
}
