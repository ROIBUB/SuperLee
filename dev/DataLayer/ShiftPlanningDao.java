package DataLayer;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** Reads and changes single rows of the shift schedule, without loading whole branches. */
@Repository
public class ShiftPlanningDao {
    private static final String KEY = " branch_id = :branch AND week_start = :week AND shift_id = :shift ";

    private final JdbcClient jdbc;

    public ShiftPlanningDao(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record ShiftRow(LocalDate date, LocalTime startTime, LocalTime endTime, boolean isVacation) {}

    public record StaffMember(String username, int branchId, LocalDate firedDate) {}

    private JdbcClient.StatementSpec sql(String sql, int branchId, LocalDate week, int shiftId) {
        return jdbc.sql(sql).param("branch", branchId).param("week", week).param("shift", shiftId);
    }

    public Optional<ShiftRow> lockShift(int branchId, LocalDate week, int shiftId) {
        return sql("SELECT date, start_time, end_time, is_vacation FROM employees.shifts WHERE" + KEY + "FOR UPDATE", branchId, week, shiftId)
                .query((rs, i) -> new ShiftRow(rs.getObject(1, LocalDate.class), rs.getObject(2, LocalTime.class),
                        rs.getObject(3, LocalTime.class), rs.getBoolean(4))).optional();
    }

    public void lockWeek(int branchId, LocalDate week) {
        jdbc.sql("SELECT shift_id FROM employees.shifts WHERE branch_id = ? AND week_start = ? ORDER BY shift_id FOR UPDATE")
                .params(branchId, week).query(Integer.class).list();
    }

    public Optional<StaffMember> findStaffMember(String username) {
        return jdbc.sql("SELECT username, branch_id, fired_date FROM employees.employees WHERE username = ?")
                .param(username)
                .query((rs, i) -> new StaffMember(rs.getString(1), rs.getInt(2), rs.getObject(3, LocalDate.class))).optional();
    }

    public boolean hasRole(String username, String role) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM employees.employee_roles WHERE username = ? AND role = ?)")
                .params(username, role).query(Boolean.class).single();
    }

    public boolean isAssigned(int branchId, LocalDate week, int shiftId, String username) {
        return findAssignedRole(branchId, week, shiftId, username).isPresent();
    }

    public Optional<String> findAssignedRole(int branchId, LocalDate week, int shiftId, String username) {
        return sql("SELECT role FROM employees.assigned_employees WHERE" + KEY + "AND username = :username LIMIT 1", branchId, week, shiftId)
                .param("username", username).query(String.class).optional();
    }

    /** Counts all roles if the role is null. */
    public int countAssigned(int branchId, LocalDate week, int shiftId, String role) {
        return sql("SELECT COUNT(*) FROM employees.assigned_employees WHERE" + KEY + "AND (CAST(:role AS text) IS NULL OR role = :role)", branchId, week, shiftId)
                .param("role", role).query(Integer.class).single();
    }

    public int getRequirement(int branchId, LocalDate week, int shiftId, String role) {
        return sql("SELECT required_amount FROM employees.shift_requirements WHERE" + KEY + "AND role = :role", branchId, week, shiftId)
                .param("role", role).query(Integer.class).optional().orElse(0);
    }

    public void saveRequirement(int branchId, LocalDate week, int shiftId, String role, int amount) {
        sql("""
                INSERT INTO employees.shift_requirements (branch_id, week_start, shift_id, role, required_amount)
                VALUES (:branch, :week, :shift, :role, :amount)
                ON CONFLICT (branch_id, week_start, shift_id, role) DO UPDATE SET required_amount = EXCLUDED.required_amount""",
                branchId, week, shiftId).param("role", role).param("amount", amount).update();
    }

    public void insertAssignment(int branchId, LocalDate week, int shiftId, String username, String role, LocalTime start, LocalTime end) {
        sql("""
                INSERT INTO employees.assigned_employees (branch_id, week_start, shift_id, username, role, start_time, end_time)
                VALUES (:branch, :week, :shift, :username, :role, :start, :end)""", branchId, week, shiftId)
                .param("username", username).param("role", role).param("start", start).param("end", end).update();
    }

    public boolean deleteAssignment(int branchId, LocalDate week, int shiftId, String username) {
        return sql("DELETE FROM employees.assigned_employees WHERE" + KEY + "AND username = :username", branchId, week, shiftId)
                .param("username", username).update() > 0;
    }

    public boolean isAvailable(int branchId, LocalDate week, int shiftId, String username, String role) {
        return sql("SELECT EXISTS (SELECT 1 FROM employees.employee_availability WHERE" + KEY + "AND username = :username AND role = :role)", branchId, week, shiftId)
                .param("username", username).param("role", role).query(Boolean.class).single();
    }

    public boolean isBookedForDelivery(int branchId, LocalDate week, int shiftId, String username) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM deliveries.driver_assignments
                               WHERE branch_id = ? AND week_start = ? AND shift_num = ? AND driver_name = ? AND assigned)""")
                .params(branchId, week, shiftId, username).query(Boolean.class).single();
    }

    public void updateTimes(int branchId, LocalDate week, int shiftId, LocalTime start, LocalTime end) {
        for (String table : List.of("shifts", "assigned_employees")) {
            sql("UPDATE employees." + table + " SET start_time = :start, end_time = :end WHERE" + KEY, branchId, week, shiftId)
                    .param("start", start).param("end", end).update();
        }
    }

    public void updateClosed(int branchId, LocalDate week, int shiftId, boolean closed) {
        sql("UPDATE employees.shifts SET is_vacation = :closed WHERE" + KEY, branchId, week, shiftId).param("closed", closed).update();
    }

    /** One line for every role of an open shift that has too few or too many employees. */
    public List<String> findStaffingProblems(int branchId, LocalDate week) {
        return jdbc.sql("""
                SELECT to_char(s.date, 'FMDay') || ' ' || s.shift_type || ' has ' || COUNT(a.username) || ' of ' || r.required_amount || ' ' || r.role
                FROM employees.shifts s
                JOIN employees.shift_requirements r USING (branch_id, week_start, shift_id)
                LEFT JOIN employees.assigned_employees a USING (branch_id, week_start, shift_id, role)
                WHERE s.branch_id = ? AND s.week_start = ? AND NOT s.is_vacation
                GROUP BY s.date, s.shift_type, shift_id, r.role, r.required_amount
                HAVING COUNT(a.username) <> r.required_amount
                ORDER BY shift_id, r.role""").params(branchId, week).query(String.class).list();
    }

    public void publish(int branchId, LocalDate week) {
        jdbc.sql("UPDATE employees.shifts SET is_published = true WHERE branch_id = ? AND week_start = ?").params(branchId, week).update();
    }

    /** A published week that is changed has to be checked and published again. */
    public void returnToDraft(int branchId, LocalDate week) {
        jdbc.sql("UPDATE employees.shifts SET is_published = false WHERE branch_id = ? AND week_start = ? AND is_published")
                .params(branchId, week).update();
    }
}
