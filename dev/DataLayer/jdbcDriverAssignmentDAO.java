package DataLayer;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class jdbcDriverAssignmentDAO implements DriverAssignmentDAO {
    private final JdbcTemplate jdbc;

    public jdbcDriverAssignmentDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void addMissing(int branchId, LocalDate weekStart, int shiftNum, List<String> drivers) {
        for (String driver : drivers) {
            jdbc.update("""
                    INSERT INTO deliveries.driver_assignments (branch_id, week_start, shift_num, driver_name, assigned)
                    VALUES (?, ?, ?, ?, FALSE) ON CONFLICT DO NOTHING""", branchId, weekStart, shiftNum, driver);
        }
    }

    @Override
    public List<String> getUnassignedDrivers(int branchId, LocalDate weekStart, int shiftNum) {
        return jdbc.queryForList("""
                SELECT driver_name FROM deliveries.driver_assignments
                WHERE branch_id = ? AND week_start = ? AND shift_num = ? AND NOT assigned
                ORDER BY driver_name""", String.class, branchId, weekStart, shiftNum);
    }

    @Override
    public boolean book(int branchId, LocalDate weekStart, int shiftNum, String driverName) {
        addMissing(branchId, weekStart, shiftNum, List.of(driverName));
        return jdbc.update("""
                UPDATE deliveries.driver_assignments SET assigned = TRUE
                WHERE branch_id = ? AND week_start = ? AND shift_num = ? AND driver_name = ? AND NOT assigned""",
                branchId, weekStart, shiftNum, driverName) == 1;
    }

    @Override
    public void release(int branchId, LocalDate weekStart, int shiftNum, String driverName) {
        jdbc.update("""
                UPDATE deliveries.driver_assignments SET assigned = FALSE
                WHERE branch_id = ? AND week_start = ? AND shift_num = ? AND driver_name = ?""",
                branchId, weekStart, shiftNum, driverName);
    }
}
