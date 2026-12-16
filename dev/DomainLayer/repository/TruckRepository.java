package DomainLayer.repository;

import DTO.EstimateWeeklyWeightDto;
import DTO.TruckDTO;
import DTO.TruckScheduleDTO;
import DataLayer.JdbcTruckScheduleDAO;
import DataLayer.TruckDAO;
import DataLayer.JdbcTruckDAO;
import DataLayer.TruckScheduleDAO;
import DomainLayer.Truck;
import DomainLayer.TruckSchedule;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;


public class TruckRepository {
    private final TruckDAO truckDAO;
    private final TruckScheduleDAO truckScheduleDAO;
    private final ArrayList<Truck> trucks;

    public TruckRepository() {
        this.truckDAO = new JdbcTruckDAO();
        this.truckScheduleDAO = new JdbcTruckScheduleDAO();
        this.trucks = new ArrayList<>();
    }

    public Truck getTruckByLicensePlate(String licensePlate) throws SQLException {
        for (Truck t : trucks) {
            if (t.getLicensePlate().equals(licensePlate)) {
                return t;
            }
        }
        TruckDTO dto = truckDAO.findByLicensePlate(licensePlate);
        System.out.println("[DEBUG] DTO: " + dto);
        if (dto == null) return null;

        Truck truck = Truck.fromDTO(dto);
        System.out.println("[DEBUG] built Truck: " + truck);

        trucks.add(truck);
        return truck;
    }

    public ArrayList<Truck> getAllTrucks() throws SQLException {
        trucks.clear();
        ArrayList<TruckDTO> dtos = truckDAO.findAll();
        for (TruckDTO dto : dtos) {
            Truck truck = Truck.fromDTO(dto);
            trucks.add(truck);
        }
        return trucks;
    }

    public void addTruck(TruckDTO truckDTO) throws SQLException {
        truckDAO.save(truckDTO);
        Truck truck = Truck.fromDTO(truckDTO);
        trucks.add(truck);
    }

    public void deleteTruck(String licensePlate) throws SQLException {
        truckDAO.delete(licensePlate);
        trucks.removeIf(t -> t.getLicensePlate().equals(licensePlate));
    }

    public void addSchedule(TruckScheduleDTO scheduleDTO) {
        truckScheduleDAO.save(TruckSchedule.fromDTO(scheduleDTO));
    }

    public TruckSchedule getSchedule(String licensePlate, int shiftNumber) {
        return truckScheduleDAO.find(licensePlate, shiftNumber);
    }

    public void updateSchedule(TruckSchedule schedule) {
        truckScheduleDAO.update(schedule);
    }

    public void deleteSchedule(String licensePlate, int shiftNumber) {
        truckScheduleDAO.delete(licensePlate, shiftNumber);
    }

    public void clearSchedules() {
        truckScheduleDAO.clearAllSchedules();
    }

    public List<TruckSchedule> getAllSchedules() {
        return truckScheduleDAO.findAll();
    }
}
