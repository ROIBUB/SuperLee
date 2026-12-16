package DomainLayer.repository;

import DTO.TruckDTO;
import DataLayer.TruckDAO;
import DataLayer.TruckScheduleDAO;
import DomainLayer.Truck;
import DomainLayer.TruckSchedule;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

@Repository
public class TruckRepository {
    private final TruckDAO truckDAO;
    private final TruckScheduleDAO truckScheduleDAO;

    public TruckRepository(TruckDAO truckDAO, TruckScheduleDAO truckScheduleDAO) {
        this.truckDAO = truckDAO;
        this.truckScheduleDAO = truckScheduleDAO;
    }

    public Truck getTruckByLicensePlate(String licensePlate) throws SQLException {
        TruckDTO dto = licensePlate == null ? null : truckDAO.findByLicensePlate(licensePlate);
        return dto == null ? null : Truck.fromDTO(dto);
    }

    public ArrayList<Truck> getAllTrucks() throws SQLException {
        ArrayList<Truck> trucks = new ArrayList<>();
        for (TruckDTO dto : truckDAO.findAll()) {
            trucks.add(Truck.fromDTO(dto));
        }
        return trucks;
    }

    public void addTruck(TruckDTO truckDTO) throws SQLException {
        truckDAO.save(truckDTO);
    }

    public void deleteTruck(String licensePlate) throws SQLException {
        truckDAO.delete(licensePlate);
    }

    public TruckSchedule getSchedule(String licensePlate, LocalDate weekStart, int shiftNumber) {
        return truckScheduleDAO.find(licensePlate, weekStart, shiftNumber);
    }

    public boolean bookTruck(String licensePlate, LocalDate weekStart, int shiftNumber, int deliveryId) {
        return truckScheduleDAO.book(licensePlate, weekStart, shiftNumber, deliveryId);
    }

    public void releaseTruck(String licensePlate, LocalDate weekStart, int shiftNumber, int deliveryId) {
        truckScheduleDAO.release(licensePlate, weekStart, shiftNumber, deliveryId);
    }

    public void clearSchedules() {
        truckScheduleDAO.clearAllSchedules();
    }
}
