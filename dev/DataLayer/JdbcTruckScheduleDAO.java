package DataLayer;

import DomainLayer.TruckSchedule;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public class JdbcTruckScheduleDAO implements TruckScheduleDAO {
    private final JdbcTemplate jdbc;

    public JdbcTruckScheduleDAO(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public TruckSchedule find(String licensePlate, LocalDate weekStart, int shiftNumber) {
        return jdbc.query("""
                        SELECT * FROM deliveries.truck_schedule
                        WHERE license_plate = ? AND week_start = ? AND shift_number = ?""",
                (rs, i) -> new TruckSchedule(rs.getString("license_plate"), rs.getInt("shift_number"),
                        rs.getString("status"), rs.getInt("assigned_delivery_id")),
                licensePlate, weekStart, shiftNumber).stream().findFirst().orElse(null);
    }

    @Override
    public boolean book(String licensePlate, LocalDate weekStart, int shiftNumber, int deliveryId) {
        return jdbc.update("""
                INSERT INTO deliveries.truck_schedule AS t (license_plate, week_start, shift_number, status, assigned_delivery_id)
                VALUES (?, ?, ?, 'Assigned', ?)
                ON CONFLICT (license_plate, week_start, shift_number)
                DO UPDATE SET status = 'Assigned', assigned_delivery_id = EXCLUDED.assigned_delivery_id
                WHERE t.status = 'Available'""", licensePlate, weekStart, shiftNumber, deliveryId) == 1;
    }

    @Override
    public void release(String licensePlate, LocalDate weekStart, int shiftNumber, int deliveryId) {
        jdbc.update("""
                UPDATE deliveries.truck_schedule SET status = 'Available', assigned_delivery_id = -1
                WHERE license_plate = ? AND week_start = ? AND shift_number = ? AND assigned_delivery_id = ?""",
                licensePlate, weekStart, shiftNumber, deliveryId);
    }

    @Override
    public void clearAllSchedules() {
        jdbc.update("DELETE FROM deliveries.truck_schedule");
    }
}
