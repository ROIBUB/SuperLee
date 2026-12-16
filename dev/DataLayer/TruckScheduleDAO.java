package DataLayer;

import DomainLayer.TruckSchedule;

import java.time.LocalDate;

/** Truck bookings per shift. */
public interface TruckScheduleDAO {
    TruckSchedule find(String licensePlate, LocalDate weekStart, int shiftNumber);
    /** Returns false if another delivery has already booked the truck for this shift. */
    boolean book(String licensePlate, LocalDate weekStart, int shiftNumber, int deliveryId);
    /** Releases the truck only if it is still booked by this delivery. */
    void release(String licensePlate, LocalDate weekStart, int shiftNumber, int deliveryId);
    void clearAllSchedules();
}
