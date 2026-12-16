package DomainLayer.repository;

import java.time.LocalDate;

import org.springframework.stereotype.Repository;

import DataLayer.*;
import DTO.*;
import DomainLayer.*;


import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Deliveries with their orders and reports. Nothing is cached: the database is the only source of truth. */
@Repository
public class DeliveryRepository {

    private final DeliveryDAO deliveryDAO;
    private final DeliveryReportDAO reportDAO;
    private final OrderReportDAO orderReportDAO;
    private final DriverAssignmentDAO driverAssignmentDao;
    private final TruckManager truckManager;
    private final ShiftController shiftController;

    public DeliveryRepository(DeliveryDAO deliveryDAO, DeliveryReportDAO reportDAO, OrderReportDAO orderReportDAO,
                              DriverAssignmentDAO driverAssignmentDao, TruckManager truckManager, ShiftController shiftController) {
        this.deliveryDAO = deliveryDAO;
        this.reportDAO = reportDAO;
        this.orderReportDAO = orderReportDAO;
        this.driverAssignmentDao = driverAssignmentDao;
        this.truckManager = truckManager;
        this.shiftController = shiftController;
    }

    //********************************** Delivery ****************************************** //

    public void saveDelivery(Delivery delivery) throws SQLException {
        delivery.setDeliveryID(deliveryDAO.save(toDTO(delivery)));
        reportDAO.save(toReportDTO(new DeliveryReport(delivery)));
    }

    public Delivery getDelivery(int deliveryId) throws SQLException {
        DeliveryDTO dto = deliveryDAO.getDelivery(deliveryId);
        return dto == null ? null : fromDTO(dto);
    }

    public Delivery lockDelivery(int deliveryId) throws SQLException {
        return deliveryDAO.lock(deliveryId) ? getDelivery(deliveryId) : null;
    }

    /** Saves the delivery and brings its report up to date. */
    public void updateDelivery(Delivery delivery) throws SQLException {
        deliveryDAO.updateDelivery(toDTO(delivery));
        DeliveryReport report = getDeliveryReport(delivery);
        if (report != null) {
            report.updateReport();
            reportDAO.updateDeliveryReport(toReportDTO(report));
        }
    }

    public void deleteDelivery(int deliveryId) throws SQLException {
        deliveryDAO.delete(deliveryId);
    }

    public List<Delivery> getAllDeliveries() throws SQLException {
        List<Delivery> allDeliveries = new ArrayList<>();
        for (DeliveryDTO dto : deliveryDAO.getAllDeliveries()) {
            allDeliveries.add(fromDTO(dto));
        }
        return allDeliveries;
    }

    /** The drivers who work in the shift and are not booked for another delivery. */
    public List<String> getAvailableDrivers(int branchId, LocalDate weekStart, int shiftNum) {
        List<String> working = shiftController.getDriversInShift(branchId, weekStart, shiftNum).stream()
                .map(Shift.AssignedEmployee::getName).toList();
        driverAssignmentDao.addMissing(branchId, weekStart, shiftNum, working);
        return driverAssignmentDao.getUnassignedDrivers(branchId, weekStart, shiftNum).stream()
                .filter(working::contains).toList();
    }

    /** Returns false if the driver is already booked in this shift. */
    public boolean bookDriver(int branchId, LocalDate weekStart, int shiftNum, String driverName) {
        return driverAssignmentDao.book(branchId, weekStart, shiftNum, driverName);
    }

    public void releaseDriver(int branchId, LocalDate weekStart, int shiftNum, String driverName) {
        driverAssignmentDao.release(branchId, weekStart, shiftNum, driverName);
    }


    //********************************** OrderReport ****************************************** //

    public void saveOrderReport(OrderReport report, int deliveryId) throws SQLException {
        OrderReportDTO dto = toOrderReportDTO(report, deliveryId);
        int generatedId = orderReportDAO.save(dto);
        report.setReportId(generatedId);
    }

    public List<OrderReport> getOrderReportsForDelivery(int deliveryId) throws SQLException {
        List<OrderReportDTO> dtos = orderReportDAO.getAllForDelivery(deliveryId);
        List<OrderReport> reports = new ArrayList<>();
        for (OrderReportDTO dto : dtos) {
            OrderReport report = fromOrderReportDTO(dto);
            reports.add(report);
        }
        return reports;
    }

    public void deleteOrderReportById(int reportId) throws SQLException {
        orderReportDAO.delete(reportId);
    }
    public void deleteOrdersBySupplier(int deliveryId, int supplierId) throws SQLException {
        List<OrderReport> reports = getOrderReportsForDelivery(deliveryId);
        for (OrderReport r : reports) {
            if (r.getSupplierId() == supplierId) {
                orderReportDAO.delete(r.getReportId());
            }
        }
    }
    private OrderReportDTO toOrderReportDTO(OrderReport report, int deliveryId) {
        return new OrderReportDTO(
                report.getReportId(),
                deliveryId,
                report.getSupplierId(),
                report.getBranchId(),
                report.getOrderId(),
                report.getWeight(),
                report.getShipmentAreaNumber()
        );
    }
    private OrderReport fromOrderReportDTO(OrderReportDTO dto) {
        return new OrderReport(
                dto.reportId(),
                dto.supplierId(),
                dto.branchId(),
                dto.orderId(),
                dto.weight(),
                dto.shipmentAreaNumber()
        );
    }



    //********************************** DeliveryReport ****************************************** //

    public DeliveryReport getDeliveryReport(int deliveryId) throws SQLException {
        Delivery delivery = getDelivery(deliveryId);
        return delivery == null ? null : getDeliveryReport(delivery);
    }

    private DeliveryReport getDeliveryReport(Delivery delivery) throws SQLException {
        DeliveryReportDTO dto = reportDAO.get(delivery.getDeliveryID());
        return dto == null ? null : fromReportDTO(dto, delivery);
    }

    public List<DeliveryReport> getAllDeliveryReports() throws SQLException {
        List<DeliveryReport> reports = new ArrayList<>();
        for (DeliveryReportDTO dto : reportDAO.getAllDeliveryReport()) {
            reports.add(fromReportDTO(dto, getDelivery(dto.deliveryId())));
        }
        return reports;
    }

    private DeliveryDTO toDTO(Delivery d) {
        return new DeliveryDTO(
                d.getDeliveryID(),
                d.getDeliveryDate(),
                d.getDeliveryDay(),
                d.getDepartureTime(),
                d.getArrivalTime(),
                d.getTruck() != null ? d.getTruck().getLicensePlate() : null,
                d.getDriver(),
                d.getSourceAdress() != null ? d.getSourceAdress() : null,
                d.getSource(),
                d.getStatus() != null ? d.getStatus().toString() : null,
                d.getTotalWeight(),
                d.getShiftID()
        );
    }


    private Delivery fromDTO(DeliveryDTO dto) throws SQLException {
        Delivery delivery = new Delivery();
        delivery.setDeliveryID(dto.id());
        delivery.setDeliveryDay(dto.deliveryDay());
        delivery.setDeliveryDate(dto.deliveryDate());
        delivery.setShiftID(dto.shiftId());

        delivery.setDepartureTime(dto.departureTime());
        delivery.setArrivalTime(dto.arrivalTime());

        delivery.setTruck(truckManager.findTruckByLicensePlate(dto.truckLicense()));
        delivery.setDriver(dto.driverId());
        delivery.setSource(dto.branchId());
        delivery.setSourceAdress(dto.sourceAddress());
        delivery.setStatus(DeliveryStatus.valueOf(dto.status()));
        delivery.getOrdersReports().addAll(getOrderReportsForDelivery(dto.id()));

        return delivery;
    }



    private DeliveryReportDTO toReportDTO(DeliveryReport report) {
        return new DeliveryReportDTO(
                report.getDelivery() != null ? report.getDelivery().getDeliveryID() : null,
                report.getSource(),
                report.getSourceId(),
                report.getTimeStamp() != null ? report.getTimeStamp().toString() : null,
                report.getDriver(),
                report.getTruck() != null ? report.getTruck().getLicensePlate() : null,
                report.getActualDepartureTime() != null ? report.getActualDepartureTime().toString() : null,
                report.getTotalWeight(),
                report.getStatus() != null ? report.getStatus().toString() : null,
                report.getNotes()
        );
    }


    private DeliveryReport fromReportDTO(DeliveryReportDTO dto, Delivery delivery) throws SQLException {
        DeliveryReport report = new DeliveryReport(delivery);
        report.getOrderReports().addAll(delivery.getOrdersReports());
        report.setSource(dto.sourceAddress());
        report.setSourceId(dto.sourceId());
        report.setTimeStamp(LocalDateTime.parse(dto.timeStamp()));
        report.setDriver(dto.driverId());
        report.setTruck(truckManager.findTruckByLicensePlate(dto.truckLicense()));

        if (dto.actualDepartureTime() != null) {
            report.setActualDepartureTime(LocalTime.parse(dto.actualDepartureTime()));
        } else {
            report.setActualDepartureTime(null);
        }

        report.setTotalWeight(dto.totalWeight());
        report.setStatus(DeliveryStatus.valueOf(dto.status()));
        report.setNotes(dto.notes());
        return report;
    }


}