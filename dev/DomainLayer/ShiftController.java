package DomainLayer;

import DataLayer.BranchProvisioner;

import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import DTO.ShiftDTO;
import DataLayer.ShiftDAO;
import java.sql.SQLException;
import DataLayer.EmployeeAvailabilityDAO;
import DomainLayer.repository.BranchRepository;

import java.util.Map;

/**
 * This class is designed to centralize the business logic related to shift management.
 * Major changes made:
 * 1. Removed nextWeeks list - now using Branch's ShiftOrganizer directly
 * 2. All shift operations are now performed through Branch
 * 3. Simplified shift history management
 * 4. Improved error handling with specific messages
 */
@Component
@Transactional(rollbackFor = Exception.class)
public class ShiftController {

    private final EmployeeController employeeController;
    private final ShiftRepository shiftRepository;
    private final BranchController branchController;
    private final ShiftDAO shiftDAO;
    private final EmployeeAvailabilityDAO availabilityDAO;
    private final ShiftPlanner shiftPlanner;
    private final BranchProvisioner branchProvisioner;
    private static final DateTimeFormatter SQL_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public ShiftController(EmployeeController employeeController, ShiftRepository shiftRepository,
                           BranchController branchController, ShiftDAO shiftDAO, EmployeeAvailabilityDAO availabilityDAO,
                           ShiftPlanner shiftPlanner, BranchProvisioner branchProvisioner) {
        this.employeeController = employeeController;
        this.shiftRepository = shiftRepository;
        this.branchController = branchController;
        this.shiftDAO = shiftDAO;
        this.availabilityDAO = availabilityDAO;
        this.shiftPlanner = shiftPlanner;
        this.branchProvisioner = branchProvisioner;
    }

    /**
     * Makes sure every branch has shifts for the current week and the next one,
     * however long ago the system was last used.
     */
    public void createMissingWeeks() {
        LocalDate weekStart = Shift.currentWeekStart();
        for (Branch branch : branchController.getAllBranches()) {
            createMissingShifts(branch, weekStart);
            createMissingShifts(branch, weekStart.plusWeeks(1));
        }
    }

    /**
     * Saves empty shifts for the given week. Shifts that already exist are not changed.
     */
    private void createMissingShifts(Branch branch, LocalDate weekStart) {
        Set<Integer> existing = new HashSet<>();
        try {
            for (ShiftDTO dto : shiftRepository.getShiftDAO().getShiftsForBranchAndWeek(branch.getBranchID(), weekStart)) {
                existing.add(dto.shiftId());
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load shifts from DB", e);
        }
        for (int i = 0; i < 14; i++) {
            if (existing.contains(i)) continue;
            Shift.shiftType shiftType = (i % 2 == 0) ? Shift.shiftType.morning : Shift.shiftType.evening;
            String start = (shiftType == Shift.shiftType.morning) ? "08:00" : "15:00";
            String end = (shiftType == Shift.shiftType.morning) ? "15:00" : "20:00";
            shiftRepository.addShift(new Shift(weekStart.plusDays(i / 2), shiftType, branch, false, i, start, end, weekStart));
        }
    }

    /**
     * Employee availability management methods
     * Now using Branch's ShiftOrganizer directly
     */
    public void pickAvailability(String userName, String requiredShifts){
        Employee e = employeeController.getEmployee(userName);
        if (e == null){
            throw BusinessException.notFound("user not found");
        }
        Branch branch = e.getBranch();
        if (!branchController.isAvailabilityOpen(branch.getBranchID())){
            throw BusinessException.rule("changes in availability are not allowed");
        }
        String[] picks = requiredShifts.trim().split("\\s+");
        int[] _picks = new int[picks.length];
        for (int i = 0; i<picks.length; i++){
            int shift = convertStringToInt(picks[i]);
            if (shift < 0 || shift > 13){
                throw BusinessException.rule("invalid shift. please choose 0-13");
            }
            _picks[i] = shift;
        }
        for (int i : _picks){
            setAvailable(branch, e, i, true);
        }
    }

    /** Replaces the availability of an employee for next week. */
    public void saveAvailability(String userName, Set<Integer> shifts) {
        Employee e = employeeController.getEmployee(userName);
        if (e == null) {
            throw BusinessException.notFound("user not found");
        }
        Branch branch = e.getBranch();
        if (!branchController.isAvailabilityOpen(branch.getBranchID())) {
            throw BusinessException.rule("changes in availability are not allowed");
        }
        for (int shiftNum = 0; shiftNum < 14; shiftNum++) {
            if (shifts.contains(shiftNum) != branch.getShiftOrganizer().isAvailableEmployee(e, shiftNum)) {
                setAvailable(branch, e, shiftNum, shifts.contains(shiftNum));
            }
        }
    }

    private void setAvailable(Branch branch, Employee e, int shiftNum, boolean available) {
        LocalDate week = branch.getShiftOrganizer().getNewShifts()[shiftNum].getWeekStart();
        if (available) {
            branch.getShiftOrganizer().addAvailableEmployee(e, shiftNum);
        } else {
            branch.getShiftOrganizer().removeAvailableEmployee(e, shiftNum);
        }
        try {
            for (String role : e.getRoles()) {
                if (available) {
                    availabilityDAO.upsertAvailability(e.getUserName(), branch.getBranchID(), week, shiftNum, role);
                } else {
                    availabilityDAO.deleteAvailability(e.getUserName(), branch.getBranchID(), week, shiftNum, role);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to save availability", ex);
        }
    }

    public String showMyAvailability(String userName){
        Employee e = employeeController.getEmployee(userName);
        if (e == null){
            throw BusinessException.notFound("user not found");
        }
        return e.getBranch().getShiftOrganizer().getEmployeeAvailability(e);
    }

    public void changeAvailability(String userName, String dayAndType){
        int shift = convertStringToInt(dayAndType);
        if (shift < 0 || shift > 13){
            throw BusinessException.rule("invalid shift. please choose 0-13");
        }
        Employee e = employeeController.getEmployee(userName);
        if (e == null){
            throw BusinessException.notFound("user not found");
        }
        Branch branch = e.getBranch();
        if (!branchController.isAvailabilityOpen(branch.getBranchID())){
            throw BusinessException.rule("changes in availability are not allowed");
        }
        if (branch.getShiftOrganizer().isAvailableEmployee(e, shift)){
            setAvailable(branch, e, shift, false);
        }else{
            setAvailable(branch, e, shift, true);
        }
    }

    /**
     * Shift viewing methods
     * Now using Branch's ShiftOrganizer directly
     */
    public String showCurrentWeek(String name){
        Employee e = employeeController.getEmployee(name);
        if (e==null){
            throw BusinessException.rule("illegal user name");
        }
        return e.getBranch().getShiftOrganizer().showCurrentWeek();
    }

    public String showMyHistory(String userName){
        Employee e = employeeController.getEmployee(userName);
        if (e == null) {
            throw BusinessException.notFound("User not found");
        }
        StringBuilder sb = new StringBuilder();
        for (Shift shift : e.getBranch().getShiftHistory()) {
            if (shift.isWorked(userName)){
                sb.append(shift.getDate().toString()).append(" ").append(shift.getShiftType()).append("\n");
            }
        }
        return sb.toString();
    }

    public void reportHours(String userName, String SID, String startTime, String endTime){
        reportHours(userName, Shift.currentWeekStart(), convertStringToInt(SID), convertStringToTime(startTime), convertStringToTime(endTime));
    }

    /** Saves the hours an employee really worked. Possible only for an own shift that has begun. */
    public void reportHours(String userName, LocalDate weekStart, int shiftId, LocalTime start, LocalTime end) {
        if (!start.isBefore(end)) {
            throw BusinessException.rule("The end time must be after the start time");
        }
        if (weekStart.plusDays(shiftId / 2).isAfter(LocalDate.now())) {
            throw BusinessException.rule("Hours can be reported only for a shift that has begun");
        }
        try {
            if (!shiftDAO.updateHours(userName, weekStart, shiftId, start, end)) {
                throw BusinessException.rule("this isn't your shift, can't report hours");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save the reported hours", e);
        }
    }

    public String showHistory(){
        StringBuilder sb = new StringBuilder();
        for (Branch branch : branchController.getAllBranches()) {
            for (Shift shift : branch.getShiftHistory()) {
                sb.append(shift.toString());
            }
        }
        return sb.toString();
    }

    /**
     * HR management methods
     * Now using Branch's ShiftOrganizer directly
     */
    public void allowAvailabilityChanges(String BID){
        setAvailabilityOpen(convertStringToInt(BID), true);
    }

    public void disableAvailabilityChanges(String BID){
        setAvailabilityOpen(convertStringToInt(BID), false);
    }

    public void setAvailabilityOpen(int branchId, boolean open) {
        branchController.requireBranch(branchId);
        branchController.setAvailabilityOpen(branchId, open);
    }

    public void setVacation(String BID, String dayAndType){
        int branchId = convertStringToInt(BID);
        int shiftNum = convertStringToInt(dayAndType);
        Branch branch = branchController.findBranchById(branchId);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        Shift[] shifts = branch.getShiftOrganizer().getNewShifts();
        Shift shift = shifts[shiftNum];
        if (shift == null) {
            throw BusinessException.notFound("Shift not found");
        }
        // Update in DB using ShiftRepository
        Shift dbShift = shiftRepository.findById(branchId, shift.getWeekStart(), shift.getShiftID());
        if (dbShift == null) {
            throw BusinessException.notFound("Shift not found in DB");
        }
        dbShift.setVacation(true);
        shiftRepository.updateShift(dbShift);
    }

    public void changeRequirement(String BID, String dayAndType, String role, String amountOfEmployees){
        int bid = convertStringToInt(BID);
        int shiftNum = convertStringToInt(dayAndType);
        if (shiftNum < 0 || shiftNum > 13){
            throw BusinessException.rule("illegal shift id. please pick 0-13");
        }
        int newAmount = convertStringToInt(amountOfEmployees);
        if (newAmount < 0){
            throw BusinessException.rule("insert positive number");
        }
        if (!employeeController.checkIfValidRole(role)){
            throw BusinessException.rule("illegal role");
        }
        Branch branch = branchController.findBranchById(bid);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }

        Shift shift = branch.getShiftOrganizer().getNewShifts()[shiftNum];
        if (shift == null) {
            throw BusinessException.notFound("Shift not found");
        }
        LocalDate weekStart = shift.getWeekStart();
        // Update requirements in DB
        try {
            shiftDAO.updateRequirement(bid, weekStart, shiftNum, role, newAmount);
            // טען מחדש את הדרישות מה-DB
            Map<String, Integer> reqs = shiftDAO.getRequirementsForShift(bid, weekStart, shiftNum);
            if (shift != null) {
                shift.getRequirements().clear();
                shift.getRequirements().putAll(reqs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update requirements in DB: " + e.getMessage(), e);
        }
    }

    public boolean isAvailableNextWeek(String userName, int branchId, int shiftNum, String role) {
        try {
            return availabilityDAO.getAvailableUsernamesForShiftAndRole(
                    branchId, Shift.currentWeekStart().plusWeeks(1), shiftNum, role).contains(userName);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load availability", e);
        }
    }

    public String showAvailableEmployees(String BID, String dayAndType, String role){
        int bid = convertStringToInt(BID);
        Branch branch = branchController.findBranchById(bid);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        int shiftNum = convertStringToInt(dayAndType);
        if (shiftNum < 0 || shiftNum > 13){
            throw BusinessException.rule("illegal shift id. please pick 0-13");
        }
        if (!employeeController.checkIfValidRole(role)){
            throw BusinessException.rule("illegal role");
        }

        // שליפת העובדים מה-DB
        try {
            Shift shift = branch.getShiftOrganizer().getNewShifts()[shiftNum];
            java.util.List<String> usernames = availabilityDAO.getAvailableUsernamesForShiftAndRole(
                    bid, shift.getWeekStart(), shiftNum, role
            );
            if (usernames.isEmpty()) {
                return "no employees available";
            }
            // החזר את רשימת השמות
            return String.join(" ", usernames);
        } catch (Exception ex) {
            return "error loading employees";
        }
    }

    // Helper to ensure time is in HH:mm:ss format
    private String toSqlTimeFormat(String time) {
        if (time != null && time.length() == 5) { // HH:mm
            return time + ":00";
        }
        return time;
    }

    public void pickEmployee(String BID, String dayAndType, String role, String employeeName){
        int branchId = convertStringToInt(BID);
        int shiftNum = convertStringToInt(dayAndType);
        if (shiftNum < 0 || shiftNum > 13){
            throw BusinessException.rule("illegal shift id. please pick 0-13");
        }
        if (!employeeController.checkIfValidRole(role)){
            throw BusinessException.rule("illegal role");
        }
        shiftPlanner.assign(branchId, nextWeek(), shiftNum, employeeName, role);
    }

    public void publishNextWeek(String BID){
        int branchId = convertStringToInt(BID);
        branchController.requireBranch(branchId);
        shiftPlanner.publish(branchId, nextWeek());
    }

    private static LocalDate nextWeek() {
        return Shift.currentWeekStart().plusWeeks(1);
    }

    public void setAsCurrentWeek(String BID) {
        int bid = convertStringToInt(BID);
        Branch branch = branchController.findBranchById(bid);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        // שלוף את המשמרות של שבוע הבא
        Shift[] nextWeek = branch.getNextWeekShifts();
        LocalDate nextSunday = nextWeek[0].getWeekStart();
        for (int i = 0; i < 14; i++) {
            // העבר את המשמרת של שבוע הבא לשבוע נוכחי
            Shift shift = nextWeek[i];
            if (shift != null) {
                shift.setCurrentWeek(true);
                shift.setNextWeek(false);
                shiftRepository.updateShift(shift);
                branch.getCurrentWeekShifts()[i] = shift;
            }
        }
        createMissingShifts(branch, nextSunday.plusWeeks(1));
    }

    public String showNextWeek(String name){
        Employee e = employeeController.getEmployee(name);
        if (e==null){
            throw BusinessException.rule("illegal user name");
        }
        return e.getBranch().getShiftOrganizer().showNextWeek();
    }

    public String HR_showCurrentWeek(String BID){
        int bid = convertStringToInt(BID);
        Branch branch = branchController.findBranchById(bid);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        return branch.getShiftOrganizer().showCurrentWeek();
    }

    public String HR_showNextWeek(String BID){
        int bid = convertStringToInt(BID);
        Branch branch = branchController.findBranchById(bid);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        return branch.getShiftOrganizer().showNextWeek();
    }

    /** The drivers assigned to one shift of the given week. */
    public List<Shift.AssignedEmployee> getDriversInShift(int branchID, LocalDate weekStart, int shiftNum) {
        if (shiftNum < 0 || shiftNum > 13) {
            throw BusinessException.rule("Illegal shift number. Please choose 0–13.");
        }
        try {
            return shiftDAO.getDrivers(branchID, weekStart, shiftNum);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load the drivers of the shift", e);
        }
    }

    public void changeTime(String BID, String dayAndType, String start, String end){
        int branchId = convertStringToInt(BID);
        int shiftNum = convertStringToInt(dayAndType);
        if (shiftNum < 0 || shiftNum > 13){
            throw BusinessException.rule("illegal shift id. please pick 0-13");
        }
        LocalTime _start = convertStringToTime(start);
        LocalTime _end = convertStringToTime(end);
        Branch branch = branchController.findBranchById(branchId);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        Shift shift = branch.getShiftOrganizer().getNewShifts()[shiftNum];
        if (shift == null) {
            throw BusinessException.notFound("Shift not found");
        }
        // עדכן בזיכרון
        shift.setStart(_start);
        shift.setEnd(_end);
        // עדכן ב-DB
        Shift dbShift = shiftRepository.findById(branchId, shift.getWeekStart(), shift.getShiftID());
        if (dbShift == null) {
            throw BusinessException.notFound("Shift not found in DB");
        }
        dbShift.setStart(_start);
        dbShift.setEnd(_end);
        shiftRepository.updateShift(dbShift);
    }

    /**
     * Helper methods for finding shifts
     * Now using Branch's arrays directly
     */
    private Shift[] getNextWeek(int BID){
        Branch branch = branchController.findBranchById(BID);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        return branch.getNextWeekShifts();
    }

    private Shift findNextWeekShift(int bid, int shiftNum){
        Branch branch = branchController.findBranchById(bid);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        return branch.getNextWeekShifts()[shiftNum];
    }

    private Shift[] getCurrentWeek(int BID){
        Branch branch = branchController.findBranchById(BID);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        return branch.getCurrentWeekShifts();
    }

    private Shift findCurrentWeekShift(int bid, int shiftNum){
        Branch branch = branchController.findBranchById(bid);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        return branch.getCurrentWeekShifts()[shiftNum];
    }

    /**
     * Utility methods
     */
    private int convertStringToInt(String st){
        int s;
        try{
            s = Integer.parseInt(st);
        }catch (RuntimeException e){
            throw BusinessException.rule("invalid value, insert a number");
        }
        return s;
    }

    private LocalTime convertStringToTime(String time){
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
        try {
            LocalTime t = LocalTime.parse(time, formatter);
            return t;
        } catch (Exception e) {
            throw BusinessException.rule("invalid time format, must be 'HH:mm'");
        }
    }


    /**
     * Branch management methods
     */
    /** Creates a branch that can be used right away: stock tables, shifts and weekly weight estimates. */
    public int addBranch(String city, int shippingArea, String phone, String name){
        int newBranchId = branchController.getBranchIds().stream().mapToInt(id -> id).max().orElse(-1) + 1;
        Branch newBranch = new Branch(newBranchId, city, shippingArea, phone, name);
        branchController.addBranch(newBranch);
        branchProvisioner.provision(newBranchId);

        createMissingShifts(newBranch, Shift.currentWeekStart());
        createMissingShifts(newBranch, nextWeek());
        return newBranchId;
    }

    public Shift getShift(int branchID, int shiftNum) {
        Branch branch = branchController.findBranchById(branchID);
        if (branch == null) {
            throw BusinessException.notFound("Branch not found");
        }
        return branch.getShiftOrganizer().getShift(shiftNum);
    }

    public String showHistoryByBranch(int branchID) {
        Branch branch = branchController.findBranchById(branchID);
        if (branch == null) return "Branch not found";
        StringBuilder sb = new StringBuilder();
        for (Shift shift : branch.getShiftHistory()) {
            sb.append(shift.toString()).append("\n");
        }
        if (sb.length() == 0) return "No shifts in history for this branch";
        return sb.toString();
    }

    public String showAllBranchesckHistory() {
        StringBuilder sb = new StringBuilder();
        for (Branch branch : branchController.getAllBranches()) {
            sb.append("Branch ").append(branch.getBranchID()).append(": ")
                    .append(branch.getCity()).append(", ")
                    .append(branch.getShippingArea()).append("\n");
            sb.append(showHistoryByBranch(branch.getBranchID())).append("\n");
        }
        return sb.toString();
    }
}