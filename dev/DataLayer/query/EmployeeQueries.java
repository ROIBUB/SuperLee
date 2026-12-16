package DataLayer.query;

import DomainLayer.BusinessException;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

import static DataLayer.query.QueryRunner.params;
import static DataLayer.query.QueryRunner.pattern;

@Repository
public class EmployeeQueries {
    private static final String EMPLOYEES = """
            SELECT * FROM (
                SELECT e.username, COALESCE(e.full_name, e.username) AS full_name, e.branch_id, b.city AS branch_city,
                       (SELECT string_agg(r.role, ',' ORDER BY r.role) FROM employees.employee_roles r WHERE r.username = e.username) AS roles,
                       (SELECT string_agg(l.license, ',' ORDER BY l.license) FROM employees.driver_licenses l WHERE l.username = e.username) AS licenses,
                       e.hourly_salary, e.start_contract, e.end_contract, e.fired_date,
                       CASE WHEN e.fired_date IS NOT NULL THEN 'DISMISSED' WHEN e.end_contract < CURRENT_DATE THEN 'CONTRACT_ENDED' ELSE 'ACTIVE' END AS status,
                       -- Only the end of the account number leaves the database
                       '•••• ' || right(e.bank_account, 3) AS bank_account, e.is_demo AS demo
                FROM employees.employees e LEFT JOIN employees.branches b USING (branch_id)) employees
            """;

    private final QueryRunner queries;

    public EmployeeQueries(QueryRunner queries) {
        this.queries = queries;
    }

    public record EmployeeRow(String username, String fullName, Integer branchId, String branchCity, String roles, String licenses, int hourlySalary,
                              LocalDate startContract, LocalDate endContract, LocalDate firedDate, String status, String bankAccount, boolean demo) {}

    public Page<EmployeeRow> findEmployees(String search, Integer branchId, String role, String status, PageRequest page) {
        return queries.page(EMPLOYEES + """
                WHERE (CAST(:search AS text) IS NULL OR username ILIKE :search OR full_name ILIKE :search)
                  AND (CAST(:branch AS integer) IS NULL OR branch_id = :branch) AND (CAST(:status AS text) IS NULL OR status = :status)
                  AND (CAST(:role AS text) IS NULL OR :role = ANY (string_to_array(roles, ',')))""",
                params("search", pattern(search), "branch", branchId, "role", role, "status", status), page, "fullName", EmployeeRow.class);
    }

    public EmployeeRow findEmployee(String username) {
        return queries.list(EMPLOYEES + "WHERE username = :username", params("username", username), EmployeeRow.class).stream().findFirst()
                .orElseThrow(() -> BusinessException.notFound("Employee not found: " + username));
    }

    public record RoleRow(String name, int employees) {}

    public List<RoleRow> findRoles() {
        return queries.list("""
                SELECT r.role_name AS name, COUNT(e.username) AS employees FROM employees.roles r
                LEFT JOIN employees.employee_roles er ON er.role = r.role_name
                LEFT JOIN employees.employees e ON e.username = er.username AND e.fired_date IS NULL
                GROUP BY r.role_name ORDER BY r.role_name""", params(), RoleRow.class);
    }

    public record BranchRow(int id, String city, int shippingArea, String phone, String contactName, int employees) {}

    public List<BranchRow> findBranches() {
        return queries.list("""
                SELECT b.branch_id AS id, b.city, b.shipping_area, b.phone, b.contact_name, COUNT(e.username) AS employees
                FROM employees.branches b LEFT JOIN employees.employees e ON e.branch_id = b.branch_id AND e.fired_date IS NULL
                GROUP BY b.branch_id ORDER BY b.branch_id""", params(), BranchRow.class);
    }
}
