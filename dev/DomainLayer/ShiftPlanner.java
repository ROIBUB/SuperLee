package DomainLayer;

import DataLayer.ShiftPlanningDao;
import DataLayer.ShiftPlanningDao.ShiftRow;
import DataLayer.ShiftPlanningDao.StaffMember;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Staffs the shifts of next week. The current week is already being worked and cannot be changed.
 * Every change locks its shift, so two managers cannot fill the same open position.
 */
@Component
@Transactional
public class ShiftPlanner {
    private final ShiftPlanningDao dao;

    public ShiftPlanner(ShiftPlanningDao dao) {
        this.dao = dao;
    }

    /** Returns whether the employee had marked this shift as available. */
    public boolean assign(int branchId, LocalDate weekStart, int shiftId, String username, String role) {
        ShiftRow shift = lockEditable(branchId, weekStart, shiftId);
        requireOpen(shift);
        StaffMember employee = dao.findStaffMember(username)
                .orElseThrow(() -> BusinessException.notFound("Employee not found: " + username));
        if (employee.firedDate() != null) {
            throw BusinessException.rule(username + " no longer works here");
        }
        if (employee.branchId() != branchId) {
            throw BusinessException.rule(username + " works in another branch");
        }
        if (!dao.hasRole(username, role)) {
            throw BusinessException.rule("the employee does not have this role");
        }
        if (dao.isAssigned(branchId, weekStart, shiftId, username)) {
            throw BusinessException.conflict("This employee is already assigned to this shift");
        }
        if (dao.countAssigned(branchId, weekStart, shiftId, role) >= dao.getRequirement(branchId, weekStart, shiftId, role)) {
            throw BusinessException.conflict("No more slots available for this role in this shift");
        }
        dao.insertAssignment(branchId, weekStart, shiftId, username, role, shift.startTime(), shift.endTime());
        dao.returnToDraft(branchId, weekStart);
        return dao.isAvailable(branchId, weekStart, shiftId, username, role);
    }

    public void unassign(int branchId, LocalDate weekStart, int shiftId, String username) {
        lockEditable(branchId, weekStart, shiftId);
        if (dao.isBookedForDelivery(branchId, weekStart, shiftId, username)) {
            throw BusinessException.conflict(username + " drives a delivery in this shift. Change the driver of the delivery first");
        }
        if (!dao.deleteAssignment(branchId, weekStart, shiftId, username)) {
            throw BusinessException.notFound("The employee is not assigned to this shift");
        }
        dao.returnToDraft(branchId, weekStart);
    }

    /** Both changes are saved or none of them. */
    public boolean move(int branchId, LocalDate weekStart, int fromShift, int toShift, String username) {
        // Always lock in the same order, so two opposite moves cannot wait for each other
        lockEditable(branchId, weekStart, Math.min(fromShift, toShift));
        lockEditable(branchId, weekStart, Math.max(fromShift, toShift));
        String role = dao.findAssignedRole(branchId, weekStart, fromShift, username)
                .orElseThrow(() -> BusinessException.notFound("The employee is not assigned to this shift"));
        unassign(branchId, weekStart, fromShift, username);
        return assign(branchId, weekStart, toShift, username, role);
    }

    public void setRequirement(int branchId, LocalDate weekStart, int shiftId, String role, int amount) {
        lockEditable(branchId, weekStart, shiftId);
        if (amount < 0 || amount > 50) {
            throw BusinessException.rule("The required number must be between 0 and 50");
        }
        if (role.equals("ShiftManager") && amount == 0) {
            throw BusinessException.rule("Every shift needs a shift manager");
        }
        int assigned = dao.countAssigned(branchId, weekStart, shiftId, role);
        if (amount < assigned) {
            throw BusinessException.conflict(assigned + " employees are already assigned as " + role + ". Remove them first");
        }
        dao.saveRequirement(branchId, weekStart, shiftId, role, amount);
        dao.returnToDraft(branchId, weekStart);
    }

    /** Raises the requirement if needed, for example when a delivery needs a driver. */
    public void requireAtLeast(int branchId, LocalDate weekStart, int shiftId, String role, int amount) {
        if (dao.lockShift(branchId, weekStart, shiftId).isPresent()
                && dao.getRequirement(branchId, weekStart, shiftId, role) < amount) {
            dao.saveRequirement(branchId, weekStart, shiftId, role, amount);
        }
    }

    public void setTimes(int branchId, LocalDate weekStart, int shiftId, LocalTime start, LocalTime end) {
        lockEditable(branchId, weekStart, shiftId);
        if (!start.isBefore(end)) {
            throw BusinessException.rule("A shift must end after it starts");
        }
        dao.updateTimes(branchId, weekStart, shiftId, start, end);
    }

    public void setClosed(int branchId, LocalDate weekStart, int shiftId, boolean closed) {
        lockEditable(branchId, weekStart, shiftId);
        if (closed && dao.countAssigned(branchId, weekStart, shiftId, null) > 0) {
            throw BusinessException.conflict("Employees are assigned to this shift. Remove them before closing it");
        }
        dao.updateClosed(branchId, weekStart, shiftId, closed);
    }

    /** A week can be published when every open shift has exactly the required employees. */
    public void publish(int branchId, LocalDate weekStart) {
        requireEditableWeek(weekStart);
        dao.lockWeek(branchId, weekStart);
        List<String> problems = dao.findStaffingProblems(branchId, weekStart);
        if (!problems.isEmpty()) {
            String more = problems.size() > 3 ? " and " + (problems.size() - 3) + " more" : "";
            throw BusinessException.rule("not match to HR requirements: " + String.join("; ", problems.subList(0, Math.min(3, problems.size()))) + more);
        }
        dao.publish(branchId, weekStart);
    }

    private ShiftRow lockEditable(int branchId, LocalDate weekStart, int shiftId) {
        requireEditableWeek(weekStart);
        return dao.lockShift(branchId, weekStart, shiftId).orElseThrow(() -> BusinessException.notFound("Shift not found"));
    }

    private static void requireOpen(ShiftRow shift) {
        if (shift.isVacation()) {
            throw BusinessException.rule("The branch is closed in this shift");
        }
    }

    private static void requireEditableWeek(LocalDate weekStart) {
        if (!weekStart.equals(Shift.currentWeekStart().plusWeeks(1))) {
            throw BusinessException.rule("Only the schedule of next week can be changed");
        }
    }
}
