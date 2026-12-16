package DomainLayer;

import java.util.Set;

import java.util.Collection;

import DataLayer.DriverDao;

import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import org.springframework.stereotype.Component;
import java.time.format.DateTimeFormatter;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

import DomainLayer.repository.BranchRepository;
import DataLayer.RoleDAO;
import DataLayer.EmployeeAvailabilityDAO;
import DomainLayer.repository.EmployeeRepository;

import java.sql.SQLException;

// This class is designed to centralize the business logic related to employees.
@Component
@Transactional(rollbackFor = Exception.class)
public class EmployeeController {
    private final EmployeeRepository employeeRepository;
    private final BranchRepository branchRepository;
    private final RoleDAO roleDAO;
    private final EmployeeAvailabilityDAO availabilityDAO;
    private final DriverDao driverDao;

    public EmployeeController(EmployeeRepository employeeRepository, BranchRepository branchRepository,
                              RoleDAO roleDAO, EmployeeAvailabilityDAO availabilityDAO, DriverDao driverDao) {
        this.employeeRepository = employeeRepository;
        this.branchRepository = branchRepository;
        this.roleDAO = roleDAO;
        this.availabilityDAO = availabilityDAO;
        this.driverDao = driverDao;
    }

    public void login(String userName, String password){
        Employee e = getEmployee(userName);
        if (e == null){
            throw BusinessException.notFound("User does not exist");
        } else {
            if (e.getFiredDate() != null) {
                throw BusinessException.rule("This account is no longer active");
            }
            if (!PasswordHasher.matches(password, e.getPassword())){
                throw BusinessException.rule("Incorrect password");
            }
            e.setIsLoggedIn(true);
            employeeRepository.updateEmployee(e);
        }
    }

    public void logout(String userName){
        Employee e = getEmployee(userName);
        if (e == null){
            throw BusinessException.notFound("User does not exist");
        }
        if (!e.getIsLoggedIn()){
            throw BusinessException.rule("You can't logout if you're not logged in.");
        }
        e.setIsLoggedIn(false);
        employeeRepository.updateEmployee(e);
    }

    public void changePassword(String userName, String newPassword){
        Employee e = getEmployee(userName);
        if (e == null){
            throw BusinessException.notFound("User does not exist");
        }
        if (!e.getIsLoggedIn()){
            throw BusinessException.rule("You can't change your password if you're not logged in.");
        }
        setPassword(e, newPassword);
    }

    private void setPassword(Employee e, String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            throw BusinessException.rule("Please enter a password");
        }
        e.setPassword(PasswordHasher.hash(newPassword));
        employeeRepository.updateEmployee(e);
    }

    /** Changes the password after checking the current one. */
    public void changePassword(String userName, String currentPassword, String newPassword) {
        Employee e = requireActive(userName);
        if (!PasswordHasher.matches(currentPassword, e.getPassword())) {
            throw BusinessException.rule("The current password is not correct");
        }
        setPassword(e, newPassword);
    }

    private Employee requireActive(String userName) {
        Employee e = employeeRepository.findByUserName(userName);
        if (e == null) {
            throw BusinessException.notFound("Employee not found: " + userName);
        }
        if (e.getFiredDate() != null) {
            throw BusinessException.rule("The employee no longer works here");
        }
        return e;
    }

    public Set<LicenseType> getLicenses(String userName) {
        return driverDao.findLicenses(userName);
    }

    /** Licences belong to drivers only. Every licence has to be listed, because none includes another. */
    public void setLicenses(String userName, Collection<LicenseType> licenses) {
        Employee e = requireActive(userName);
        if (!licenses.isEmpty() && !e.getRoles().contains(Role.DRIVER)) {
            throw BusinessException.rule("Only an employee with the role Driver can hold driving licences");
        }
        driverDao.replaceLicenses(userName, licenses);
    }

    public void removeRoleFromEmployee(String userName, String role) {
        Employee e = requireActive(userName);
        if (!e.getRoles().contains(role)) {
            throw BusinessException.notFound("The employee does not have the role " + role);
        }
        if (e.getRoles().size() == 1) {
            throw BusinessException.rule("An employee needs at least one role");
        }
        try {
            roleDAO.removeRoleFromEmployee(userName, role);
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to remove role from employee", ex);
        }
        if (role.equals(Role.DRIVER)) {
            driverDao.replaceLicenses(userName, List.of());
        }
        if (role.equals("ShiftManager")) {
            e.setShiftManager(false);
            employeeRepository.updateEmployee(e);
        }
    }

    public int daysLeftForContract(String userName){
        Employee e = getEmployee(userName);
        if (e == null){
            throw BusinessException.notFound("User does not exist");
        }
        if (!e.getIsLoggedIn()){
            throw BusinessException.rule("You must login");
        }
        LocalDate end = e.getEndContract();
        LocalDate start = LocalDate.now();
        return (int) (ChronoUnit.DAYS.between(start, end));
    }

    public void addRoleToEmployee(String employeeName, String role){
        Employee e = getEmployee(employeeName);
        if (e == null){
            throw BusinessException.notFound("Employee does not exist in the system.");
        }
        if (!checkIfValidRole(role)){
            throw BusinessException.notFound("Invalid role, This role does not exist in the system.");
        }
        try {
            if (role.equals("ShiftManager")){
                e.setShiftManager(true);
                employeeRepository.updateEmployee(e);
                for (String _role : getRoles()){
                    if (!_role.equals("HrManager") ){
                        roleDAO.assignRoleToEmployee(employeeName, _role);
                    }
                }
            }
            else{
                roleDAO.assignRoleToEmployee(employeeName, role);
            }
        } catch (java.sql.SQLException ex) {
            throw new RuntimeException("Failed to assign role to employee", ex);
        }
    }

    public void hireEmployee(String BID, String employeeName, String bankAccount, String role , String enterPassword,int salary){
        Employee e = getEmployee(employeeName);
        if (e != null){
            throw BusinessException.rule("A user with this name already exists.");
        }
        if (!checkIfValidUserName(employeeName)){
            throw BusinessException.rule("UserName cannot include white spaces");
        }
        if (!checkIfValidRole(role)){
            throw BusinessException.notFound("invalid role, This role does not exist in the system.");
        }
        if (salary < 34){
            throw BusinessException.rule("Invalid salary, the entered salary is less than the legal minimum wage.");
        }
        if (enterPassword.isEmpty()){
            throw BusinessException.rule("Please enter a password");
        }
        int bid = convertStringToInt(BID);
        Branch branch = branchRepository.findById(bid);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        Employee employee = new Employee(branch, employeeName, bankAccount, salary, PasswordHasher.hash(enterPassword));
        employeeRepository.addEmployee(employee);
        addRoleToEmployee(employeeName, role);
    }

    public String fireEmployee(String employeeName){
        Employee e = getEmployee(employeeName);
        if (e == null){
            throw BusinessException.notFound("userName isn't exist");
        }
        if (e.getFiredDate() != null) {
            throw BusinessException.rule("The employee was already dismissed");
        }
        e.setEndContract(LocalDate.now());
        e.setFiredDate(LocalDate.now());
        if (e.getBranch() != null) {
            e.getBranch().removeEmployee(e);
            e.getBranch().addFiredEmployee(e);
        }
        employeeRepository.updateEmployee(e);
        return employeeName + " is fired";
    }

    public void changeEmployeeHourly(String employeeName, String newHourlySalary){
        Employee e = getEmployee(employeeName);
        if (e == null){
            throw BusinessException.notFound("userName isn't exist");
        }
        int newSalary = convertStringToInt(newHourlySalary);
        if (newSalary < 34){
            throw BusinessException.rule("Invalid salary, the entered salary is less than the legal minimum wage.");
        }
        e.setHourlySalary(newSalary);
        employeeRepository.updateEmployee(e);
    }

    public void extendContract(String employeeName, String endContractDate){
        Employee e = getEmployee(employeeName);
        if (e == null){
            throw BusinessException.notFound("userName isn't exist");
        }
        LocalDate date = stringToDateOrException(endContractDate);
        if (e.getFiredDate() != null || !date.isAfter(LocalDate.now())) {
            throw BusinessException.rule("A contract can be extended only for an active employee and to a future date");
        }
        e.setEndContract(date);
        employeeRepository.updateEmployee(e);
    }

    public Employee getEmployee(String userName){
        Employee emp = employeeRepository.findByUserName(userName);
        if (emp != null && emp.getBranch() != null) {
            // Load availability from DB
            try {
                int branchId = emp.getBranch().getBranchID();
                // Availability is always given for next week's shifts
                LocalDate weekStart = Shift.currentWeekStart().plusWeeks(1);
                var records = availabilityDAO.getAvailabilityForEmployee(userName, branchId, weekStart);
                ShiftOrginizer org = emp.getBranch().getShiftOrganizer();
                for (var rec : records) {
                    Shift[] shifts = org.getNewShifts();
                    if (rec.shiftId >= 0 && rec.shiftId < shifts.length && shifts[rec.shiftId] != null) {
                        // Add employee as available for this shift
                        shifts[rec.shiftId].addAvailableEmployee(emp);
                    }
                }
            } catch (SQLException e) {
                throw new RuntimeException("Failed to load employee availability", e);
            }
        }
        return emp;
    }

    public ArrayList<Employee> getEmployees() {
        return new ArrayList<>(employeeRepository.getAllEmployees());
    }

    public void getInOrKickOut(String userName){
        Employee e = getEmployee(userName);
        if (e == null){
            throw BusinessException.notFound("User doesn't exist");
        }
        if (!e.getIsLoggedIn()){
            throw BusinessException.rule("not logged in");
        }
    }

    public void HR_Or_KickOut(String userName){
        Employee e = getEmployee(userName);
        if (e == null){
            throw BusinessException.notFound("User does not exist");
        }
        if (!e.isHrManager() && !e.getRoles().contains("HR")){
            throw BusinessException.rule("you are not HR");
        }
        if (!e.getIsLoggedIn()){
            throw BusinessException.rule("hello HR Manager, please login to the system");
        }
    }

    public Branch getBranchById(int bid) {
        return branchRepository.findById(bid);
    }

    public boolean checkIfValidRole(String role){
        return getRoles().contains(role);
    }

    public List<String> getRoles() {
        try {
            return roleDAO.getAllRoles().roles();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load roles", e);
        }
    }

    public void createRole(String role) {
        if (role == null || role.isBlank()) {
            throw BusinessException.rule("Role name cannot be empty");
        }
        if (checkIfValidRole(role)) {
            throw BusinessException.rule("This role already exists");
        }
        try {
            roleDAO.addRole(role);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to add role", e);
        }
    }

    public void exceptionIfInvalidBID(String BID){
        int bid = convertStringToInt(BID);
        Branch branch = branchRepository.findById(bid);
        if (branch == null) {
            throw BusinessException.rule("illegal BID");
        }
    }

    private int convertStringToInt(String shift){
        int s;
        try{
            s = Integer.parseInt(shift);
        }catch (RuntimeException e){
            throw BusinessException.rule("invalid value, you must provide a number");
        }
        return s;
    }

    private boolean checkIfValidUserName(String name){
        return !name.matches(".*\\s.*");
    }

    private LocalDate stringToDateOrException(String date){
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        try {
            return LocalDate.parse(date, formatter);
        } catch (Exception e) {
            throw BusinessException.rule("Invalid date format. Please use yyyy-MM-dd format.");
        }
    }

    public ArrayList<Employee> getFiredEmployees() {
        ArrayList<Employee> all = new ArrayList<>(employeeRepository.getAllEmployees());
        ArrayList<Employee> fired = new ArrayList<>();
        for (Employee e : all) {
            if (e.getFiredDate() != null) {
                fired.add(e);
            }
        }
        return fired;
    }
}
