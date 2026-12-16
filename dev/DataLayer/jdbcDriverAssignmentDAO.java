package DataLayer;

import DTO.DriverAssignmentDTO;
import DomainLayer.Shift;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Driver bookings for the shifts of the current week. */
public class jdbcDriverAssignmentDAO implements DriverAssignmentDAO {
    @Override
    public List<String> getUnassignedDrivers(int branchId, int shiftNum) throws Exception {
        List<String> result = new ArrayList<>();
        try (Connection conn = DatabaseConnector.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(
                    "SELECT driver_name FROM deliveries.driver_assignments WHERE branch_id = ? AND shift_num = ? AND week_start = ? AND assigned = FALSE");
            stmt.setInt(1, branchId);
            stmt.setInt(2, shiftNum);
            stmt.setDate(3, Date.valueOf(Shift.currentWeekStart()));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                result.add(rs.getString("driver_name"));
            }
        }
        return result;
    }

    @Override
    public boolean hasAssignments(int branchId, int shiftNum) throws Exception {
        try (Connection conn = DatabaseConnector.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM deliveries.driver_assignments WHERE branch_id = ? AND shift_num = ? AND week_start = ?");
            stmt.setInt(1, branchId);
            stmt.setInt(2, shiftNum);
            stmt.setDate(3, Date.valueOf(Shift.currentWeekStart()));
            ResultSet rs = stmt.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    @Override
    public void insertDriverAssignments(List<DriverAssignmentDTO> assignments) throws Exception {
        try (Connection conn = DatabaseConnector.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(
                    "INSERT INTO deliveries.driver_assignments (branch_id, shift_num, driver_name, week_start, assigned) VALUES (?, ?, ?, ?, FALSE)");
            for (DriverAssignmentDTO dto : assignments) {
                stmt.setInt(1, dto.getBranchId());
                stmt.setInt(2, dto.getShiftNum());
                stmt.setString(3, dto.getDriverName());
                stmt.setDate(4, Date.valueOf(Shift.currentWeekStart()));
                stmt.addBatch();
            }
            stmt.executeBatch();
        }
    }

    @Override
    public void markDriverAsAssigned(int branchId, int shiftNum, String driverName) throws Exception {
        setAssigned(branchId, shiftNum, driverName, true);
    }

    @Override
    public void markDriverAsAvailable(int branchId, int shiftNum, String driverName) throws Exception {
        setAssigned(branchId, shiftNum, driverName, false);
    }

    private void setAssigned(int branchId, int shiftNum, String driverName, boolean assigned) throws Exception {
        try (Connection conn = DatabaseConnector.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(
                    "UPDATE deliveries.driver_assignments SET assigned = ? WHERE branch_id = ? AND shift_num = ? AND driver_name = ? AND week_start = ?");
            stmt.setBoolean(1, assigned);
            stmt.setInt(2, branchId);
            stmt.setInt(3, shiftNum);
            stmt.setString(4, driverName);
            stmt.setDate(5, Date.valueOf(Shift.currentWeekStart()));
            stmt.executeUpdate();
        }
    }
}