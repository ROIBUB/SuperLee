package ApiLayer;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import support.ApiTest;
import support.DatabaseExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityApiTest extends ApiTest {
    private static final String CASHIER = "e_1_b0_Cashier";
    private static final String HR = "Hr_0";
    private static final String CLIENT = "X-SuperLee-Client";

    @Test
    void requestsWithoutAValidTokenAreRejected() throws Exception {
        mvc.perform(get("/products", null)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/products", "not-a-token")).andExpect(status().isUnauthorized());
    }

    @Test
    void aWrongPasswordAndAnUnknownUserGetTheSameAnswer() throws Exception {
        for (String user : new String[]{CASHIER, "nobody"}) {
            mvc.perform(post("/auth/login", null, "{\"username\":\"" + user + "\",\"password\":\"wrong\"}"))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));
        }
    }

    @Test
    void repeatedWrongPasswordsAreThrottled() throws Exception {
        String body = "{\"username\":\"e_3_b1_Cashier\",\"password\":\"wrong\"}";
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/auth/login", null, body)).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/auth/login", null, body)).andExpect(status().isTooManyRequests());
    }

    @Test
    void everyRoleReachesOnlyItsOwnModules() throws Exception {
        String cashier = tokenOf(CASHIER);
        mvc.perform(get("/products", cashier)).andExpect(status().isOk());
        for (String path : new String[]{"/employees", "/deliveries", "/orders", "/suppliers", "/inventory/shortages"}) {
            mvc.perform(get(path, cashier)).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
        mvc.perform(post("/employees/e_2_b0_Cashier/dismissal", cashier, "")).andExpect(status().isForbidden());
        assertEquals(0, DatabaseExtension.jdbc().queryForObject(
                "SELECT COUNT(*) FROM employees.employees WHERE username = 'e_2_b0_Cashier' AND fired_date IS NOT NULL", Integer.class));
    }

    @Test
    void responsesNeverContainPasswordsOrAccountNumbers() throws Exception {
        String body = mvc.perform(get("/employees?size=100", tokenOf(HR))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertFalse(body.contains("$2a$"));
        assertFalse(body.contains("password"));
        assertFalse(body.contains("IL001CAS"));
    }

    @Test
    void theSessionCookieIsProtectedAndEndsWithTheLogout() throws Exception {
        MvcResult login = mvc.perform(post("/auth/login", null, credentials(CASHIER))).andExpect(status().isOk()).andReturn();
        String header = login.getResponse().getHeader("Set-Cookie");
        assertTrue(header.contains("HttpOnly") && header.contains("SameSite=Strict") && header.contains("Secure"), header);
        Cookie cookie = login.getResponse().getCookie("superlee_session");

        mvc.perform(post("/auth/refresh", null, "").cookie(cookie).header(CLIENT, "web")).andExpect(status().isOk())
                .andExpect(jsonPath("$.user.username").value(CASHIER));
        // Another web site cannot send the header
        mvc.perform(post("/auth/refresh", null, "").cookie(cookie)).andExpect(status().isBadRequest());
        mvc.perform(post("/auth/logout", null, "").cookie(cookie).header(CLIENT, "web")).andExpect(status().isNoContent());
        mvc.perform(post("/auth/refresh", null, "").cookie(cookie).header(CLIENT, "web")).andExpect(status().isNoContent());
    }

    @Test
    void aDismissedEmployeeLosesAccessAtOnce() throws Exception {
        String cashier = tokenOf(CASHIER);
        mvc.perform(post("/employees/" + CASHIER + "/dismissal", tokenOf(HR), "")).andExpect(status().isOk());

        mvc.perform(get("/products", cashier)).andExpect(status().isUnauthorized());
        mvc.perform(post("/auth/login", null, credentials(CASHIER))).andExpect(status().isUnauthorized());
    }

    @Test
    void changingThePasswordIsNotPossibleForADemoAccount() throws Exception {
        mvc.perform(post("/auth/password", tokenOf(CASHIER), "{\"currentPassword\":\"" + CASHIER + "\",\"newPassword\":\"Another-123\"}"))
                .andExpect(status().isUnprocessableContent());

        DatabaseExtension.jdbc().update("UPDATE employees.employees SET is_demo = false WHERE username = ?", CASHIER);
        mvc.perform(post("/auth/password", tokenOf(CASHIER), "{\"currentPassword\":\"" + CASHIER + "\",\"newPassword\":\"Another-123\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/auth/login", null, "{\"username\":\"" + CASHIER + "\",\"password\":\"Another-123\"}")).andExpect(status().isOk());
    }

    @Test
    void theDemoLoginIsClosedOutsideTheDemo() throws Exception {
        mvc.perform(get("/auth/demo", null)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post("/auth/demo", null, "{\"account\":\"admin\"}")).andExpect(status().isNotFound());
    }

    @Test
    void invalidInputIsReportedPerField() throws Exception {
        mvc.perform(post("/employees", tokenOf(HR), "{\"username\":\"a b\",\"hourlySalary\":10}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.username").exists()).andExpect(jsonPath("$.fieldErrors.hourlySalary").exists())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    @Test
    void sortingCannotBeUsedToInjectSql() throws Exception {
        mvc.perform(get("/products?sort=name;DROP", tokenOf(CASHIER))).andExpect(status().isBadRequest());
        mvc.perform(get("/products?sort=password", tokenOf(CASHIER))).andExpect(status().isUnprocessableContent());
    }
}
