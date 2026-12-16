package ServiceLayer;

import ServiceLayer.account.Account;
import ServiceLayer.account.AccountDao;
import ServiceLayer.account.DemoProperties;
import DataLayer.ShiftPlanningDao;
import DataLayer.query.DeliveryQueries;
import DataLayer.query.EmployeeQueries;
import DataLayer.query.EmployeeQueries.EmployeeRow;
import DomainLayer.BusinessException;
import DomainLayer.EmployeeController;
import DomainLayer.LicenseType;
import DomainLayer.Role;
import DomainLayer.Shift;
import DomainLayer.ShiftController;
import DomainLayer.ShiftPlanner;
import ServiceLayer.ActivityLog.Module;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** Changes to the staff, made through the API. */
@Service
@Transactional(rollbackFor = Exception.class)
public class EmployeeOperations {
    private static final String HR = "HrManager";

    private final EmployeeController employees;
    private final ShiftController shifts;
    private final ShiftPlanner planner;
    private final ShiftPlanningDao shiftDao;
    private final EmployeeQueries queries;
    private final DeliveryQueries deliveries;
    private final AccountDao accounts;
    private final DemoProperties demo;
    private final JdbcClient jdbc;
    private final ActivityLog activity;

    public EmployeeOperations(EmployeeController employees, ShiftController shifts, ShiftPlanner planner, ShiftPlanningDao shiftDao, EmployeeQueries queries,
                              DeliveryQueries deliveries, AccountDao accounts, DemoProperties demo, JdbcClient jdbc, ActivityLog activity) {
        this.employees = employees;
        this.shifts = shifts;
        this.planner = planner;
        this.shiftDao = shiftDao;
        this.queries = queries;
        this.deliveries = deliveries;
        this.accounts = accounts;
        this.demo = demo;
        this.jdbc = jdbc;
        this.activity = activity;
    }

    public record NewEmployee(String username, String fullName, int branchId, String role, String password, int hourlySalary,
                              String bankAccount, Set<LicenseType> licenses) {}

    public void hire(Account actor, NewEmployee employee) {
        requireGrantable(actor, employee.role());
        if (employees.getEmployee(employee.username()) != null) {
            throw BusinessException.conflict("The user name " + employee.username() + " is already taken");
        }
        employees.hireEmployee(String.valueOf(employee.branchId()), employee.username(), employee.bankAccount(), employee.role(),
                employee.password(), employee.hourlySalary());
        setFullName(employee.username(), employee.fullName());
        if (!employee.licenses().isEmpty()) {
            employees.setLicenses(employee.username(), employee.licenses());
        }
        activity.log(Module.EMPLOYEES, employee.username(), "Hired " + employee.fullName() + " as " + employee.role());
    }

    public void rename(String username, String fullName) {
        requireActive(username);
        requireNotDemoLogin(username);
        setFullName(username, fullName);
        activity.log(Module.EMPLOYEES, username, "Changed the name of " + username + " to " + fullName);
    }

    private void setFullName(String username, String fullName) {
        jdbc.sql("UPDATE employees.employees SET full_name = ? WHERE username = ?").params(fullName, username).update();
    }

    public void changeSalary(String username, int hourlySalary) {
        EmployeeRow employee = requireActive(username);
        employees.changeEmployeeHourly(username, String.valueOf(hourlySalary));
        activity.log(Module.EMPLOYEES, username, "Changed the salary of " + employee.fullName());
    }

    public void extendContract(String username, LocalDate endDate) {
        EmployeeRow employee = requireActive(username);
        requireNotDemoLogin(username);
        if (!endDate.isAfter(LocalDate.now())) {
            throw BusinessException.rule("A contract can be extended only to a future date");
        }
        jdbc.sql("UPDATE employees.employees SET end_contract = ? WHERE username = ?").params(endDate, username).update();
        activity.log(Module.EMPLOYEES, username, "Extended the contract of " + employee.fullName() + " to " + endDate);
    }

    public void addRole(Account actor, String username, String role) {
        EmployeeRow employee = requireActive(username);
        requireNotDemoLogin(username);
        requireGrantable(actor, role);
        if (roles(employee).contains(role)) {
            throw BusinessException.conflict(employee.fullName() + " already has this role");
        }
        employees.addRoleToEmployee(username, role);
        activity.log(Module.EMPLOYEES, username, "Gave " + employee.fullName() + " the role " + role);
    }

    public void removeRole(Account actor, String username, String role) {
        EmployeeRow employee = requireActive(username);
        requireNotDemoLogin(username);
        if (actor.username().equals(username) && role.equals(HR)) {
            throw BusinessException.rule("You cannot remove your own HR role");
        }
        if (role.equals(Role.DRIVER)) {
            requireNoOpenDeliveries(employee);
        }
        employees.removeRoleFromEmployee(username, role);
        activity.log(Module.EMPLOYEES, username, "Removed the role " + role + " from " + employee.fullName());
    }

    public void setLicenses(String username, Set<LicenseType> licenses) {
        EmployeeRow employee = requireActive(username);
        employees.setLicenses(username, licenses);
        activity.log(Module.EMPLOYEES, username, "Updated the driving licences of " + employee.fullName());
    }

    /** Ends the employment. The employee leaves the schedule of next week and is logged out everywhere. */
    public void dismiss(Account actor, String username) {
        EmployeeRow employee = requireActive(username);
        if (actor.username().equals(username)) {
            throw BusinessException.rule("You cannot dismiss yourself");
        }
        requireNotDemoLogin(username);
        requireNoOpenDeliveries(employee);
        LocalDate nextWeek = Shift.currentWeekStart().plusWeeks(1);
        for (int shiftId = 0; shiftId < 14; shiftId++) {
            if (shiftDao.isAssigned(employee.branchId(), nextWeek, shiftId, username)) {
                planner.unassign(employee.branchId(), nextWeek, shiftId, username);
            }
        }
        employees.fireEmployee(username);
        accounts.deleteRefreshTokens(username);
        activity.log(Module.EMPLOYEES, username, "Dismissed " + employee.fullName());
    }

    public void createRole(Account actor, String role) {
        requireRealUser(actor);
        employees.createRole(role);
        activity.log(Module.EMPLOYEES, role, "Created the role " + role);
    }

    public int createBranch(Account actor, String city, int shippingArea, String phone, String contactName) {
        requireRealUser(actor);
        int id = shifts.addBranch(city, shippingArea, phone, contactName);
        activity.log(Module.EMPLOYEES, id, "Opened the branch " + city);
        return id;
    }

    private EmployeeRow requireActive(String username) {
        EmployeeRow employee = queries.findEmployee(username);
        if (employee.firedDate() != null) {
            throw BusinessException.rule(employee.fullName() + " no longer works here");
        }
        return employee;
    }

    private static List<String> roles(EmployeeRow employee) {
        return employee.roles() == null ? List.of() : List.of(employee.roles().split(","));
    }

    private void requireNoOpenDeliveries(EmployeeRow employee) {
        if (deliveries.findDrivers().stream().anyMatch(d -> d.username().equals(employee.username()) && d.openDeliveries() > 0)) {
            throw BusinessException.conflict(employee.fullName() + " still drives an open delivery. Change its driver first");
        }
    }

    private static void requireGrantable(Account actor, String role) {
        if (actor.demo() && role.equals(HR)) {
            throw BusinessException.rule("A demo account cannot give the HR role to others");
        }
    }

    private static void requireRealUser(Account actor) {
        if (actor.demo()) {
            throw BusinessException.rule("This system setting cannot be changed in the demo");
        }
    }

    private void requireNotDemoLogin(String username) {
        if (demo.isLoginAccount(username)) {
            throw BusinessException.rule("This account is part of the demo login and cannot be changed");
        }
    }
}
