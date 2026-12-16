package DataLayer.query;

import DomainLayer.BusinessException;
import DomainLayer.Shift;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static DataLayer.query.QueryRunner.params;

@Repository
public class ShiftQueries {
    private final QueryRunner queries;

    public ShiftQueries(QueryRunner queries) {
        this.queries = queries;
    }

    public record Requirement(int shiftId, String role, int required, int assigned) {}

    public record Assignment(int shiftId, String username, String fullName, String role, boolean available, boolean drivesDelivery,
                             LocalTime startTime, LocalTime endTime) {}

    private record ShiftRow(int shiftId, LocalDate date, String shiftType, LocalTime startTime, LocalTime endTime, boolean closed, boolean published) {}

    public record ShiftView(int shiftId, LocalDate date, String shiftType, LocalTime startTime, LocalTime endTime, boolean closed,
                            List<Requirement> requirements, List<Assignment> employees) {}

    public record Week(int branchId, LocalDate weekStart, boolean published, boolean editable, boolean availabilityOpen, List<ShiftView> shifts) {}

    public Week findWeek(int branchId, LocalDate weekStart) {
        Map<String, Object> key = params("branch", branchId, "week", weekStart);
        List<ShiftRow> shifts = queries.list("""
                SELECT shift_id, date, shift_type, start_time, end_time, COALESCE(is_vacation, false) AS closed, COALESCE(is_published, false) AS published
                FROM employees.shifts WHERE branch_id = :branch AND week_start = :week ORDER BY shift_id""", key, ShiftRow.class);
        if (shifts.isEmpty()) {
            throw BusinessException.notFound("There is no schedule for this week");
        }
        Map<Integer, List<Requirement>> requirements = queries.list("""
                SELECT r.shift_id, r.role, r.required_amount AS required, COUNT(a.username) AS assigned
                FROM employees.shift_requirements r LEFT JOIN employees.assigned_employees a USING (branch_id, week_start, shift_id, role)
                WHERE r.branch_id = :branch AND r.week_start = :week GROUP BY r.shift_id, r.role, r.required_amount ORDER BY r.role""", key, Requirement.class)
                .stream().collect(Collectors.groupingBy(Requirement::shiftId));
        Map<Integer, List<Assignment>> employees = queries.list("""
                SELECT a.shift_id, a.username, COALESCE(e.full_name, e.username) AS full_name, a.role,
                       EXISTS (SELECT 1 FROM employees.employee_availability v WHERE v.username = a.username AND v.branch_id = a.branch_id
                               AND v.week_start = a.week_start AND v.shift_id = a.shift_id) AS available,
                       EXISTS (SELECT 1 FROM deliveries.driver_assignments d WHERE d.driver_name = a.username AND d.branch_id = a.branch_id
                               AND d.week_start = a.week_start AND d.shift_num = a.shift_id AND d.assigned) AS drives_delivery,
                       a.start_time, a.end_time
                FROM employees.assigned_employees a JOIN employees.employees e USING (username)
                WHERE a.branch_id = :branch AND a.week_start = :week ORDER BY a.role, full_name""", key, Assignment.class)
                .stream().collect(Collectors.groupingBy(Assignment::shiftId));
        boolean availabilityOpen = queries.one("SELECT availability_open FROM employees.branches WHERE branch_id = :branch", key, Boolean.class);
        return new Week(branchId, weekStart, shifts.stream().allMatch(ShiftRow::published),
                weekStart.equals(Shift.currentWeekStart().plusWeeks(1)), availabilityOpen,
                shifts.stream().map(s -> new ShiftView(s.shiftId(), s.date(), s.shiftType(), s.startTime(), s.endTime(), s.closed(),
                        requirements.getOrDefault(s.shiftId(), List.of()), employees.getOrDefault(s.shiftId(), List.of()))).toList());
    }

    public record Candidate(String username, String fullName, String roles, String licenses, boolean available, boolean assigned, int weeklyShifts) {}

    /** Employees of the branch who could work in the shift, those who are available first. */
    public List<Candidate> findCandidates(int branchId, LocalDate weekStart, int shiftId, String role) {
        return queries.list("""
                SELECT e.username, COALESCE(e.full_name, e.username) AS full_name,
                       (SELECT string_agg(r.role, ',' ORDER BY r.role) FROM employees.employee_roles r WHERE r.username = e.username) AS roles,
                       (SELECT string_agg(l.license, ',' ORDER BY l.license) FROM employees.driver_licenses l WHERE l.username = e.username) AS licenses,
                       EXISTS (SELECT 1 FROM employees.employee_availability v WHERE v.username = e.username AND v.branch_id = :branch
                               AND v.week_start = :week AND v.shift_id = :shift) AS available,
                       EXISTS (SELECT 1 FROM employees.assigned_employees a WHERE a.username = e.username AND a.branch_id = :branch
                               AND a.week_start = :week AND a.shift_id = :shift) AS assigned,
                       (SELECT COUNT(*) FROM employees.assigned_employees a WHERE a.username = e.username AND a.week_start = :week) AS weekly_shifts
                FROM employees.employees e
                WHERE e.branch_id = :branch AND e.fired_date IS NULL
                  AND (CAST(:role AS text) IS NULL OR EXISTS (SELECT 1 FROM employees.employee_roles r WHERE r.username = e.username AND r.role = :role))
                ORDER BY available DESC, weekly_shifts, full_name""",
                params("branch", branchId, "week", weekStart, "shift", shiftId, "role", role), Candidate.class);
    }

    public record MyShift(LocalDate weekStart, int shiftId, LocalDate date, String shiftType, String role, LocalTime startTime, LocalTime endTime, boolean canReportHours) {}

    /** Published shifts of one employee. */
    public List<MyShift> findShiftsOf(String username, LocalDate from, LocalDate to) {
        return queries.list("""
                SELECT a.week_start, a.shift_id, s.date, s.shift_type, a.role, a.start_time, a.end_time, s.date <= CURRENT_DATE AS can_report_hours
                FROM employees.assigned_employees a JOIN employees.shifts s USING (branch_id, week_start, shift_id)
                WHERE a.username = :username AND s.is_published AND s.date BETWEEN :from AND :to ORDER BY s.date, a.shift_id""",
                params("username", username, "from", from, "to", to), MyShift.class);
    }

    public record Availability(LocalDate weekStart, boolean open, List<Integer> shifts) {}

    public Availability findAvailability(String username, int branchId) {
        LocalDate week = Shift.currentWeekStart().plusWeeks(1);
        return new Availability(week,
                queries.one("SELECT availability_open FROM employees.branches WHERE branch_id = :branch", params("branch", branchId), Boolean.class),
                queries.list("""
                        SELECT DISTINCT shift_id FROM employees.employee_availability
                        WHERE username = :username AND branch_id = :branch AND week_start = :week ORDER BY shift_id""",
                        params("username", username, "branch", branchId, "week", week), Integer.class));
    }
}
