package ServiceLayer;

import DataLayer.query.ShiftQueries;
import DataLayer.query.ShiftQueries.Week;
import DomainLayer.ShiftController;
import DomainLayer.ShiftPlanner;
import ServiceLayer.ActivityLog.Module;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

/** Changes to the weekly schedule, made through the API. Every change returns the complete new week. */
@Service
@Transactional(rollbackFor = Exception.class)
public class ShiftOperations {
    private final ShiftPlanner planner;
    private final ShiftController shifts;
    private final ShiftQueries queries;
    private final ActivityLog activity;

    public ShiftOperations(ShiftPlanner planner, ShiftController shifts, ShiftQueries queries, ActivityLog activity) {
        this.planner = planner;
        this.shifts = shifts;
        this.queries = queries;
        this.activity = activity;
    }

    public record ShiftKey(int branchId, LocalDate weekStart, int shiftId) {
        @Override
        public String toString() {
            return DayOfWeek.of((shiftId / 2 + 6) % 7 + 1).toString().toLowerCase() + (shiftId % 2 == 0 ? " morning" : " evening");
        }
    }

    public Week assign(ShiftKey shift, String username, String role) {
        planner.assign(shift.branchId(), shift.weekStart(), shift.shiftId(), username, role);
        return changed(shift, "Assigned " + username + " as " + role + " on " + shift);
    }

    public Week unassign(ShiftKey shift, String username) {
        planner.unassign(shift.branchId(), shift.weekStart(), shift.shiftId(), username);
        return changed(shift, "Removed " + username + " from " + shift);
    }

    public Week move(ShiftKey from, int toShift, String username) {
        planner.move(from.branchId(), from.weekStart(), from.shiftId(), toShift, username);
        return changed(from, "Moved " + username + " from " + from + " to " + new ShiftKey(from.branchId(), from.weekStart(), toShift));
    }

    public Week setRequirement(ShiftKey shift, String role, int amount) {
        planner.setRequirement(shift.branchId(), shift.weekStart(), shift.shiftId(), role, amount);
        return changed(shift, "Set the need for " + role + " on " + shift + " to " + amount);
    }

    public Week update(ShiftKey shift, LocalTime start, LocalTime end, boolean closed) {
        planner.setTimes(shift.branchId(), shift.weekStart(), shift.shiftId(), start, end);
        planner.setClosed(shift.branchId(), shift.weekStart(), shift.shiftId(), closed);
        return changed(shift, closed ? "Closed the branch on " + shift : "Changed the hours of " + shift);
    }

    public Week publish(int branchId, LocalDate weekStart) {
        planner.publish(branchId, weekStart);
        activity.log(Module.SHIFTS, branchId, "Published the schedule of " + activity.city(branchId) + " for the week of " + weekStart);
        return queries.findWeek(branchId, weekStart);
    }

    public void setAvailabilityOpen(int branchId, boolean open) {
        shifts.setAvailabilityOpen(branchId, open);
        activity.log(Module.SHIFTS, branchId, (open ? "Opened" : "Closed") + " the availability form of " + activity.city(branchId));
    }

    private Week changed(ShiftKey shift, String summary) {
        activity.log(Module.SHIFTS, shift.branchId(), summary + " (" + activity.city(shift.branchId()) + ")");
        return queries.findWeek(shift.branchId(), shift.weekStart());
    }
}
