package DomainLayer;

import DTO.DeliveryRequestDto;
import DTO.EstimateWeeklyWeightDto;
import DTO.TruckScheduleDTO;
import DataLayer.DatabaseConnector;
import DataLayer.JdbcDeliveryRequestDao;
import DomainLayer.repository.BranchRepository;
import DomainLayer.repository.DeliveryRepository;
import DomainLayer.repository.DeliveryRequestRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;


import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Component
public class DeliveryManager {

    private final DeliveryRepository deliveryRepository = new DeliveryRepository();
    private DeliveryRequestRepository deliveryRequestRepository;
    private static DeliveryManager instance = null;



    private DeliveryManager() {
        deliveryRequestRepository = new DeliveryRequestRepository(
                new JdbcDeliveryRequestDao(new JdbcTemplate(DatabaseConnector.getDataSource()))
        );
    }


    public static DeliveryManager getInstance() {
        if (instance == null) {
            instance = new DeliveryManager();
        }
        return instance;
    }

    private int getShiftOfToday() {
        DayOfWeek today = LocalDate.now().getDayOfWeek();

        switch (today) {
            case SUNDAY:
                return 0;
            case MONDAY:
                return 2;
            case TUESDAY:
                return 4;
            case WEDNESDAY:
                return 6;
            case THURSDAY:
                return 8;
            case FRIDAY:
                return 10;
            case SATURDAY:
                return 12;
            default:
                throw new IllegalStateException("Unknown day: " + today);
        }
    }


    public Delivery createNewDelivery() throws Exception {
        Delivery delivery = new Delivery();
        DeliveryReport deliveryReport = new DeliveryReport(delivery);
        delivery.setDeliveryDate(LocalDate.now());
        delivery.setShiftID(getShiftOfToday());

        deliveryRepository.saveDelivery(delivery);
        deliveryRepository.saveDeliveryReport(deliveryReport);
        return delivery;
    }

    public Delivery getDeliveryById(int id) throws Exception {
        return deliveryRepository.getDelivery(id);
    }

    public Status doesDeliveryExists(int deliveryId) throws Exception {
        if (getDeliveryById(deliveryId) == null) {
            return Status.failure;
        }
        return Status.success;
    }

    public DeliveryReport getDeliveryReportById(int id) throws SQLException {
        return deliveryRepository.getDeliveryReport(id);
    }

    public boolean canSetDeliveryStatus(int deliveryId, String status) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null) {
            return false;
        }

        DeliveryStatus statusEnum;
        try {
            statusEnum = DeliveryStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return false;
        }
        ArrayList<DeliveryStatus> possibleNextStatus = delivery.getStatus().getPossibleNextStatus();

        return possibleNextStatus.contains(statusEnum);
    }

    public Status setDeliveryStatus(int deliveryId, String status) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null) {
            return Status.failure;
        }
        DeliveryStatus statusString = DeliveryStatus.valueOf(status.toUpperCase());

        delivery.setStatus(statusString);
        deliveryRepository.saveDelivery(delivery);
        DeliveryReport deliveryReport = this.getDeliveryReportById(delivery.getDeliveryID());
        if (deliveryReport != null) {
            deliveryReport.updateReport();
            deliveryRepository.updateDeliveryReport(deliveryReport);
        }
        return Status.success;
    }



    // new function
    private Shift.AssignedEmployee matchDriverToTruck(List<Shift.AssignedEmployee> drivers, Truck truck) {
        String requiredRole = "Driver_" + truck.getRequiredLicense().name().toUpperCase();
        for (Shift.AssignedEmployee driver : drivers) {
            if (driver.getRole().equals(requiredRole)) {
                return driver;
            }
        }
        return null;
    }


    public Status canSetTruckForDelivery(int deliveryId, String licensePlate) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null) {
            return Status.failure;
        }

        Truck truck = TruckManager.getInstance().findTruckByLicensePlate(licensePlate);
        if (truck == null) {
            return Status.truckNotFound;
        }


        if (delivery.getStatus() != DeliveryStatus.assignedDriver) {
            return Status.failure;
        }

        if (!truck.canCarry(delivery.getOrdersWeight())){
            return Status.overWeight;
        }
        TruckSchedule schedule = TruckManager.getInstance()
                .getTruckSchedule(licensePlate, delivery.getShiftID());
        if (schedule == null) {
            return Status.success;
        }
        if (!"Available".equals(schedule.getStatus())) {
            return Status.truckUnavailable;
        }

        return Status.success;
    }


    public Status setTruckForDelivery(int deliveryId, String licensePlate) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        Truck truck = TruckManager.getInstance().findTruckByLicensePlate(licensePlate);

        if (delivery == null || truck == null) {
            return Status.failure;
        }

        if (!truck.canCarry(delivery.getOrdersWeight())) {
            return Status.overWeight;
        }

        // The driver is assigned before the truck is known. If that driver does not hold
        // the licence for this truck, a free driver of the same shift who does takes over.
        String newDriver = null;
        String driverName = delivery.getDriver();
        if (driverName != null) {
            List<String> freeDrivers = deliveryRepository.getAvailableDriversOrLoad(delivery.getSource(), delivery.getShiftID());
            List<Shift.AssignedEmployee> shiftDrivers = ShiftController.getInstance()
                    .getDriversInShift(delivery.getSource(), delivery.getShiftID());

            if (matchDriverToTruck(shiftDrivers.stream().filter(d -> d.getName().equals(driverName)).toList(), truck) == null) {
                Shift.AssignedEmployee qualified = matchDriverToTruck(
                        shiftDrivers.stream().filter(d -> freeDrivers.contains(d.getName())).toList(), truck);
                if (qualified == null) {
                    return Status.driverMismatch;
                }
                newDriver = qualified.getName();
            }
        }

        TruckSchedule schedule = TruckManager.getInstance().getTruckSchedule(licensePlate, delivery.getShiftID());

        if (schedule == null) {
            TruckManager.getInstance().addTruckSchedule(
                    new TruckScheduleDTO(licensePlate, delivery.getShiftID(), "Available", deliveryId));
            schedule = TruckManager.getInstance().getTruckSchedule(licensePlate, delivery.getShiftID());
        }

        if (!"Available".equals(schedule.getStatus())) {
            return Status.truckUnavailable;
        }

        schedule.setStatus("Assigned");
        schedule.setAssignedDeliveryId(deliveryId);
        TruckManager.getInstance().updateTruckSchedule(schedule);

        // updating old truck schedule
        releaseTruck(delivery);
        delivery.setTruck(truck);

        if (newDriver != null) {
            releaseDriver(delivery);
            deliveryRepository.markDriverAsAssigned(delivery.getSource(), delivery.getShiftID(), newDriver);
            delivery.setDriver(newDriver);
        }

        DeliveryReport deliveryReport = getDeliveryReportById(deliveryId);
        deliveryReport.updateReport();
        deliveryRepository.updateDelivery(delivery);
        deliveryRepository.updateDeliveryReport(deliveryReport);
        return Status.success;
    }

    private void releaseTruck(Delivery delivery) {
        if (delivery.getTruck() == null) return;

        TruckSchedule schedule = TruckManager.getInstance()
                .getTruckSchedule(delivery.getTruck().getLicensePlate(), delivery.getShiftID());
        // The truck may already be booked by another delivery, for example in a later week
        if (schedule != null && schedule.getAssignedDeliveryId() == delivery.getDeliveryID()) {
            schedule.setStatus("Available");
            schedule.setAssignedDeliveryId(-1);
            TruckManager.getInstance().updateTruckSchedule(schedule);
        }
    }

    private void releaseDriver(Delivery delivery) throws Exception {
        // Bookings are kept per week, so a delivery of an earlier week no longer blocks its driver
        if (delivery.getDriver() == null || delivery.getDeliveryDate() == null
                || delivery.getDeliveryDate().isBefore(Shift.currentWeekStart())) return;

        deliveryRepository.markDriverAsAvailable(delivery.getSource(), delivery.getShiftID(), delivery.getDriver());
    }

    private Status setDriverToDelivery(Delivery delivery, String driver) throws SQLException {
        if (driver == null || delivery == null) {
            return Status.failure;
        }

        delivery.setDriver(driver);
        delivery.setStatus(DeliveryStatus.assignedDriver);

        DeliveryReport report = getDeliveryReportById(delivery.getDeliveryID());
        report.updateReport();
        deliveryRepository.updateDelivery(delivery);
        deliveryRepository.updateDeliveryReport(report);

        return Status.success;
    }


    public Status assignDriverForDelivery(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null) {
            return Status.failure;
        }

        int branchId = delivery.getSource();
        int shiftId = delivery.getShiftID();

        List<String> availableDriverNames = deliveryRepository.getAvailableDriversOrLoad(branchId, shiftId);
        if (availableDriverNames.isEmpty()) {
            System.out.println("DEBUG - No drivers available in DB or ShiftController");
            return Status.failure;
        }

        String selectedDriver = availableDriverNames.get(0);
        List<Shift.AssignedEmployee> allDrivers = ShiftController.getInstance().getDriversInShift(branchId, shiftId);
        Shift.AssignedEmployee driverObj = allDrivers.stream()
                .filter(d -> d.getName().equals(selectedDriver))
                .findFirst()
                .orElse(null);

        if (driverObj == null) {
            System.out.println("DEBUG - Driver object not found in shift list");
            return Status.failure;
        }

        deliveryRepository.markDriverAsAssigned(branchId, shiftId, selectedDriver);
        return setDriverToDelivery(delivery, selectedDriver);
    }



    public String getDriverName(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        return delivery.getDriver();
    }



    public Status canAssignDriverForDelivery(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null ||
                (delivery.getStatus() != DeliveryStatus.planned && delivery.getStatus() != DeliveryStatus.locked) ||
                delivery.getSource() == -1) {
            return Status.failure;
        }

        int branchId = delivery.getSource();
        int shiftID = delivery.getShiftID();

        List<String> availableDrivers = deliveryRepository.getAvailableDriversOrLoad(branchId, shiftID);
        return availableDrivers.isEmpty() ? Status.failure : Status.success;
    }




    public boolean isDeliveryUpdatable(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        return delivery != null && delivery.getStatus() == DeliveryStatus.planned;
    }


    public Status canSetSourceForDelivery(int deliveryId, int sourceAddress) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        ;
        Branch source = BranchController.getInstance(new BranchRepository()).findBranchById(sourceAddress);

        if (delivery == null || source == null) {
            return Status.failure;
        }
        if (delivery.getStatus() != DeliveryStatus.planned) {
            return Status.failure;
        }
        return Status.success;
    }

    public Status setSourceForDelivery(int deliveryId, int sourceId) throws Exception {

        Delivery delivery = getDeliveryById(deliveryId);
        Branch source = BranchController.getInstance(new BranchRepository()).findBranchById(sourceId);

        delivery.setSource(sourceId);
        delivery.setSourceAdress(source.getCity());
        DeliveryReport deliveryReport = this.getDeliveryReportById(delivery.getDeliveryID());
        deliveryReport.updateReport();
        deliveryRepository.updateDelivery(delivery);
        deliveryRepository.updateDeliveryReport(deliveryReport);
        return Status.success;
    }

    public Status canCloseDelivery(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null) {
            return Status.failure;
        }
        if (delivery.getStatus() != DeliveryStatus.planned) {
            return Status.failure;
        }
        return Status.success;
    }

    public void closeDelivery(int deliveryId) throws Exception {
        Delivery delivery = deliveryRepository.getDelivery(deliveryId);

        String licenseType = delivery.getTruck().getRequiredLicense().toString().toUpperCase();
        String sourceId = String.valueOf(delivery.getSource());
        String shiftId = String.valueOf(delivery.getShiftID());
        String role = "Driver" + "_" + licenseType;
        ShiftController.getInstance().changeRequirement(sourceId, shiftId, role, "1");

        ShiftController.getInstance().changeRequirement(sourceId, shiftId, "StoreKeeper", "1");

        Set<Integer> destinationBranchIds = new HashSet<>();
        for (OrderReport report : delivery.getOrdersReports()) {
            if (report.getBranchId() != delivery.getSource()) {
                destinationBranchIds.add(report.getBranchId());
            }
        }
        for (int branchId : destinationBranchIds) {
            ShiftController.getInstance().changeRequirement(String.valueOf(branchId), shiftId, "StoreKeeper", "1");
        }
        delivery.setStatus(DeliveryStatus.locked);

        deliveryRepository.updateDelivery(delivery);
        DeliveryReport report = getDeliveryReportById(deliveryId);
        report.updateReport();
        deliveryRepository.updateDeliveryReport(report);
    }

    public String showDeliveryReport(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        DeliveryReport dr = getDeliveryReportById(delivery.getDeliveryID());
        dr.updateReport();
        return dr.toString();
    }

    public String showAllDeliveries() throws SQLException {
        StringBuilder sb = new StringBuilder();

        List<DeliveryReport> reportList = deliveryRepository.getAllDeliveryReports();
        for (DeliveryReport dr : reportList) {
            sb.append(dr.toString());
        }
        return sb.toString();
    }

    public Status multipleShipmentAreas(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null) {
            return Status.failure;
        }

        Set<Integer> uniqueAreas = new HashSet<>();
        for (OrderReport report : delivery.getOrdersReports()) {
            uniqueAreas.add(report.getShipmentAreaNumber());
        }

        return uniqueAreas.size() > 1 ? Status.success : Status.failure;
    }


    public Status canBeDispatchDelivery(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null) {
            return Status.failure;
        }

        String d = delivery.getDriver();
        Truck t = delivery.getTruck();
        if (d == null) {
            throw new DeliveryException("Driver not assigned");
        }
        if (t == null) {
            throw new DeliveryException("Truck not assigned");
        }
        for (OrderReport report : delivery.getOrdersReports()) {
            DeliveryRequest req = deliveryRequestRepository.getSpecificDeliveryRequest(report.getBranchId(), report.getOrderId());
            if (!req.getStatus().equalsIgnoreCase("ASSIGNED")) {
                throw new DeliveryException("All orders must be assigned before dispatch.");
            }
        }
        if (delivery.getStatus() != DeliveryStatus.assignedDriver) {
            throw new DeliveryException("Driver has not been assigned to a delivery");
        }
        if (delivery.getDriver() == null) {
            throw new DeliveryException("Driver not assigned");
        }
        if (delivery.getTruck() == null) {
            throw new DeliveryException("Truck not assigned");
        }
        if (delivery.getOrdersReports().isEmpty()) {
            throw new DeliveryException("Delivery has no destinations");
        }
        if (delivery.getSource() == -1) {
            throw new DeliveryException("Source not assigned");
        }
        if (delivery.getTotalWeight() > delivery.getTruck().getMaxWeight()) {
            throw new WeightException("Truck is overloaded");
        }
        return Status.success;
    }


    public Status dispatchDelivery(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);

        delivery.setStatus(DeliveryStatus.inProgress);
        delivery.setDepartureTime(LocalTime.now());
        DeliveryReport deliveryReport = getDeliveryReportById(delivery.getDeliveryID()); // ← שמירה למשתנה
        deliveryReport.updateReport();
        deliveryRepository.updateDelivery(delivery);
        deliveryRepository.updateDeliveryReport(deliveryReport);

        for (OrderReport order : delivery.getOrdersReports()) {
            deliveryRequestRepository.updateOrderStatus(order.getBranchId(), order.getOrderId(), "SENT");
        }
        return Status.success;
    }

    public Status canReportArrival(int deliveryId, int branchId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null || delivery.getStatus() != DeliveryStatus.inProgress) {
            return Status.failure;
        }
        for (OrderReport order : delivery.getOrdersReports()) {
            if (order.getBranchId() == branchId && !hasArrived(order)) {
                return Status.success;
            }
        }
        return Status.noOrders;
    }

    /** The truck has reached the branch, so the branch can now receive its orders. */
    public Status reportArrival(int deliveryId, int branchId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        for (OrderReport order : delivery.getOrdersReports()) {
            if (order.getBranchId() == branchId) {
                deliveryRequestRepository.updateOrderStatus(branchId, order.getOrderId(), "ARRIVED");
            }
        }
        delivery.setArrivalTime(LocalTime.now());
        deliveryRepository.updateDelivery(delivery);
        return Status.success;
    }

    private boolean hasArrived(OrderReport order) {
        DeliveryRequest request = deliveryRequestRepository.getSpecificDeliveryRequest(order.getBranchId(), order.getOrderId());
        return request != null && request.getStatus().equalsIgnoreCase("ARRIVED");
    }

    public Status canCompleteDelivery(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null) {
            return Status.failure;
        }
        if (delivery.getStatus() != DeliveryStatus.inProgress) {
            throw new DeliveryException("Delivery is not in-progress");
        }
        for (OrderReport order : delivery.getOrdersReports()) {
            if (!hasArrived(order)) {
                return Status.ordersNotArrived;
            }
        }
        return Status.success;
    }


    public Status completeDelivery(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);

        delivery.setStatus(DeliveryStatus.completed);
        DeliveryReport deliveryReport = getDeliveryReportById(delivery.getDeliveryID());
        deliveryReport.updateReport();
        deliveryRepository.updateDelivery(delivery);
        deliveryRepository.updateDeliveryReport(deliveryReport);

        releaseTruck(delivery);
        releaseDriver(delivery);
        return Status.success;
    }


    public Status setDeliveryTimes(int deliveryId, int deliveryDay, String departureTimeStr, String arrivalTimeStr) {
        try {
            LocalTime departureTime = parseTimeFromString(departureTimeStr);
            LocalTime arrivalTime = parseTimeFromString(arrivalTimeStr);

            if (!arrivalTime.isAfter(departureTime)) {
                return Status.invalidTimeOrder;
            }
            Delivery delivery = getDeliveryById(deliveryId);
            if (delivery == null) {
                return Status.failure;
            }
            delivery.setDeliveryDay(deliveryDay);
            delivery.setDepartureTime(departureTime);
            delivery.setArrivalTime(arrivalTime);
            delivery.setShiftID(calculateShiftNumber(deliveryDay, departureTime));
            deliveryRepository.updateDelivery(delivery);
            deliveryRepository.updateDeliveryReport(deliveryRepository.getDeliveryReport(deliveryId));

            return Status.success;
        } catch (Exception e) {
            return Status.failure;
        }
    }

    public int calculateShiftNumber(int deliveryDay, LocalTime departureTime) {
        int dayIndex = deliveryDay - 1;
        int shiftInDay = departureTime.isBefore(LocalTime.of(15, 00)) ? 0 : 1;
        return dayIndex * 2 + shiftInDay;
    }

    private LocalTime parseTimeFromString(String timeStr) {
        try {
            return LocalTime.parse(timeStr);
        } catch (Exception e) {
            throw new RuntimeException("Invalid time format");
        }
    }

    public boolean isDeliveryOverWeight(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null || delivery.getTruck() == null) return false;
        return delivery.getTotalWeight() > delivery.getTruck().getMaxWeight();
    }

    public boolean isTruckAssigned(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        return delivery != null && delivery.getTruck() != null;
    }

    public static DeliveryRequestDto toDto(DeliveryRequest r) {
        return new DeliveryRequestDto(
                r.getBranchId(),
                r.getOrderId(),
                r.getSupplierId(),
                String.join(",", r.getSuppliersSupplyDays().stream().map(DayOfWeek::name).toList()),
                r.getShipmentArea(),
                r.getOrderDate(),
                r.getTotalWeight(),
                r.getStatus(),
                r.getOrderType().name()
        );
    }


    public List<DeliveryRequestDto> getTodayOrders() {
        List<DeliveryRequest> domainOrders = deliveryRequestRepository.getTodayOrders();

        List<DeliveryRequestDto> dtoList = new ArrayList<>();
        for (DeliveryRequest r : domainOrders) {
            dtoList.add(toDto(r));
        }
        return dtoList;
    }



    public List<DeliveryRequestDto> getTodayAllOrders() {
        List<DeliveryRequest> domainOrders = deliveryRequestRepository.getTodayAllOrders(); // שים לב לשם החדש

        List<DeliveryRequestDto> dtoList = new ArrayList<>();
        for (DeliveryRequest r : domainOrders) {
            dtoList.add(toDto(r));
        }
        return dtoList;
    }

    public List<Integer> getBranchesWithOrdersToday() {
        return deliveryRequestRepository.getBranchesWithOrdersToday();
    }

    // Once the truck has left, its orders can no longer be changed
    private boolean hasLeft(Delivery delivery) {
        return delivery.getStatus() == DeliveryStatus.inProgress
                || delivery.getStatus() == DeliveryStatus.completed
                || delivery.getStatus() == DeliveryStatus.cancelled;
    }

    public Status canAddOrderToDelivery(int deliveryId, int branchId, int orderId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null || hasLeft(delivery))  {
            return Status.failure;
        }

        DeliveryRequest order = deliveryRequestRepository.getSpecificDeliveryRequest(branchId, orderId);
        if (order == null) {
            return Status.notFound;
        }
        if (!order.getStatus().equalsIgnoreCase("WAIT")) {
            return Status.invalidOrderStatus;
        }
        if (delivery.getOrdersReports().isEmpty()) {
            if (branchId != delivery.getSource()) {
                return Status.sourceMismatch;
            }
        }

        if (delivery.containsOrderReport(branchId, orderId)) {
            return Status.failure;
        }
        return Status.success;
    }
    public Status addOrderToDelivery(int deliveryId, int branchId, int orderId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        DeliveryRequest order = deliveryRequestRepository.getSpecificDeliveryRequest(branchId, orderId);

        OrderReport report = new OrderReport(0, order.getSupplierId(), branchId, orderId, order.getTotalWeight(), branchId);
        deliveryRepository.saveOrderReport(report, deliveryId);
        delivery.addOrderReport(report);

        DeliveryReport deliveryReport = getDeliveryReportById(deliveryId);
        deliveryReport.addOrderReport(report);

        deliveryRepository.updateDelivery(delivery);
        deliveryReport.updateReport();
        deliveryRepository.updateDeliveryReport(deliveryReport);

        deliveryRequestRepository.updateOrderStatus(branchId, orderId, "ASSIGNED");

        return Status.success;
    }


    public Status canRemoveOrderFromDelivery(int deliveryId, int branchId, int orderId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null || hasLeft(delivery))  {
            return Status.failure;
        }
        if (!delivery.containsOrderReport(branchId, orderId)) {
            return Status.failure;
        }
        OrderReport toRemove = delivery.getOrderReportByBranchAndOrder(branchId, orderId);

        List<OrderReport> currentOrders = delivery.getOrdersReports();
        if (!currentOrders.isEmpty() && currentOrders.get(0).equals(toRemove)) {
            return Status.cannotRemoveFirstSourceOrder;
        }

        DeliveryRequest order = deliveryRequestRepository.getSpecificDeliveryRequest(branchId, orderId);
        if (order == null){
            return Status.failure;
        }
        return Status.success;
    }
    public Status removeOrderFromDelivery(int deliveryId, int branchId, int orderId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        DeliveryReport report = getDeliveryReportById(deliveryId);
        DeliveryRequest order = deliveryRequestRepository.getSpecificDeliveryRequest(branchId, orderId);
        OrderReport toRemove = delivery.getOrderReportByBranchAndOrder(branchId, orderId);

        if (toRemove == null) {
            return Status.failure;
        }
        delivery.removeSpecificOrder(order.getSupplierId(), branchId, orderId);
        report.removeSpecificOrder(order.getSupplierId(), branchId, orderId);

        deliveryRepository.deleteOrderReportById(toRemove.getReportId());

        deliveryRepository.updateDelivery(delivery);
        report.updateReport();
        deliveryRepository.updateDeliveryReport(report);
        deliveryRequestRepository.updateOrderStatus(branchId, orderId, "WAIT");

        return Status.success;
    }
    public Status canAddAllOrdersBySupplier(int deliveryId, int supplierId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null || hasLeft(delivery)) {
            return Status.failure;
        }

        List<DeliveryRequest> orders = deliveryRequestRepository.getOrdersBySupplier(supplierId);
        if (orders.isEmpty()) {
            return Status.noOrders;
        }

        boolean allExist = true;
        for (DeliveryRequest order : orders) {
            if (!delivery.containsOrderReport(order.getBranchId(), order.getOrderId())) {
                allExist = false;
                break;
            }
        }

        if (allExist) {
            return Status.alreadyExists;
        }

        return Status.success;
    }


    public Status addAllOrdersBySupplier(int deliveryId, int supplierId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);

        for (DeliveryRequest order : deliveryRequestRepository.getOrdersBySupplier(supplierId)) {
            // Orders that are already on a delivery must not be added again
            if (order.getStatus().equalsIgnoreCase("WAIT")
                    && !delivery.containsOrderReport(order.getBranchId(), order.getOrderId())) {
                addOrderToDelivery(deliveryId, order.getBranchId(), order.getOrderId());
            }
        }
        return Status.success;
    }
    public Status canRemoveAllOrdersOfSupplier(int deliveryId, int supplierId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null || hasLeft(delivery)) {
            return Status.failure;
        }

        boolean found = false;
        for (OrderReport report : delivery.getOrdersReports()) {
            if (report.getSupplierId() == supplierId) {
                found = true;
                break;
            }
        }

        return found ? Status.success : Status.notFound;
    }


    public Status removeAllOrdersOfSupplier(int deliveryId, int supplierId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        DeliveryReport report = getDeliveryReportById(deliveryId);

        List<OrderReport> orders = delivery.getOrdersReports();
        if (orders.isEmpty()) return Status.notFound;

        OrderReport first = orders.get(0);

        List<OrderReport> toRemove = orders.stream()
                .filter(r -> r.getSupplierId() == supplierId)
                .filter(r -> !r.equals(first))
                .toList();

        if (toRemove.isEmpty()) {
            return Status.cannotRemoveFirstOrderOnly;
        }

        for (OrderReport r : toRemove) {
            delivery.removeSpecificOrder(r.getSupplierId(), r.getBranchId(), r.getOrderId());
            report.removeSpecificOrder(r.getSupplierId(), r.getBranchId(), r.getOrderId());
            deliveryRepository.deleteOrderReportById(r.getReportId());
            deliveryRequestRepository.updateOrderStatus(r.getBranchId(), r.getOrderId(), "WAIT");
        }

        report.updateReport();
        deliveryRepository.updateDelivery(delivery);
        deliveryRepository.updateDeliveryReport(report);

        return Status.success;
    }

    public boolean  canCreateDelivery(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        List<OrderReport> orders = delivery.getOrdersReports();

        double maxWeight = delivery.getTruck().getMaxWeight();
        double totalWeight = delivery.getTruck().getTruckWeight();

        for (OrderReport order : orders) {
            totalWeight += order.getWeight();
        }

        return totalWeight < maxWeight;
    }

    public Status canDelayOrdersForNextSupplierDay() {
        try {
            List<DeliveryRequest> waitingOrders = deliveryRequestRepository.getTodayAllOrders()
                    .stream()
                    .filter(order -> order.getStatus().equalsIgnoreCase("WAIT"))
                    .toList();

            return waitingOrders.isEmpty() ? Status.failure : Status.success;
        } catch (Exception e) {
            System.err.println("Error while checking if delay is possible: " + e.getMessage());
            return Status.failure;
        }
    }

    public Status delayOrdersForNextSupplierDay() {
        try {
            List<DeliveryRequest> waitingOrders = this.deliveryRequestRepository.getTodayAllOrders()
                    .stream()
                    .filter(order -> order.getStatus().equalsIgnoreCase("WAIT"))
                    .toList();

            LocalDate today = LocalDate.now();

            for (DeliveryRequest order : waitingOrders) {
                Set<DayOfWeek> supplyDays = order.getSuppliersSupplyDays();

                LocalDate nextValidDate = null;
                for (int i = 1; i <= 7; i++) {
                    LocalDate candidate = today.plusDays(i);
                    if (supplyDays.contains(candidate.getDayOfWeek())) {
                        nextValidDate = candidate;
                        break;
                    }
                }

                if (nextValidDate != null) {
                    deliveryRequestRepository.updateOrderDate(order.getBranchId(), order.getOrderId(), nextValidDate);
                }
            }

            return Status.success;

        } catch (Exception e) {
            System.err.println("Error while delaying orders: " + e.getMessage());
            return Status.failure;
        }
    }

}