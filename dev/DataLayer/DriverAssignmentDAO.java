package DataLayer;

import java.time.LocalDate;
import java.util.List;

/** Driver bookings per shift. A driver without a row has not been asked for yet. */
public interface DriverAssignmentDAO {
    void addMissing(int branchId, LocalDate weekStart, int shiftNum, List<String> drivers);
    List<String> getUnassignedDrivers(int branchId, LocalDate weekStart, int shiftNum);
    /** Returns false if the driver is already booked in this shift. */
    boolean book(int branchId, LocalDate weekStart, int shiftNum, String driverName);
    void release(int branchId, LocalDate weekStart, int shiftNum, String driverName);
}
