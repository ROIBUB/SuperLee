package DomainLayer;

import DataLayer.DriverDao;

import org.springframework.transaction.annotation.Transactional;

import DTO.DeliveryRequestDto;
import DomainLayer.repository.DeliveryRepository;
import DomainLayer.repository.DeliveryRequestRepository;
import org.springframework.stereotype.Component;


import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Component
@Transactional(rollbackFor = Exception.class)
public class DeliveryManager {

    private final DeliveryRepository deliveryRepository;
    private final DeliveryRequestRepository deliveryRequestRepository;
    private final TruckManager truckManager;
    private final ShiftController shiftController;
    private final BranchController branchController;
    private final ShiftPlanner shiftPlanner;
    private final DriverDao driverDao;

    public DeliveryManager(DeliveryRepository deliveryRepository, DeliveryRequestRepository deliveryRequestRepository,
                           TruckManager truckManager, ShiftController shiftController, BranchController branchController,
                           ShiftPlanner shiftPlanner, DriverDao driverDao) {
        this.deliveryRepository = deliveryRepository;
        this.deliveryRequestRepository = deliveryRequestRepository;
        this.truckManager = truckManager;
        this.shiftController = shiftController;
        this.branchController = branchController;
        this.shiftPlanner = shiftPlanner;
        this.driverDao = driverDao;
    }

    /** Trucks and drivers are booked for the week of the delivery. */
    private static LocalDate weekOf(Delivery delivery) {
        LocalDate date = delivery.getDeliveryDate() != null ? delivery.getDeliveryDate() : LocalDate.now();
        return Shift.weekStartOf(date);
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
        delivery.setDeliveryDate(LocalDate.now());
        delivery.setShiftID(getShiftOfToday());

        deliveryRepository.saveDelivery(delivery);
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
        deliveryRepository.updateDelivery(delivery);
        return Status.success;
    }



    /** A driver may drive a truck only with exactly the licence the truck requires. */
    private boolean mayDrive(String driver, Truck truck) {
        return driverDao.findLicenses(driver).contains(truck.getRequiredLicense());
    }

    public Status canSetTruckForDelivery(int deliveryId, String licensePlate) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null) {
            return Status.failure;
        }

        Truck truck = truckManager.findTruckByLicensePlate(licensePlate);
        if (truck == null) {
            return Status.truckNotFound;
        }


        if (delivery.getStatus() != DeliveryStatus.assignedDriver) {
            return Status.failure;
        }

        if (!truck.canCarry(delivery.getOrdersWeight())){
            return Status.overWeight;
        }
        TruckSchedule schedule = truckManager
                .getTruckSchedule(licensePlate, weekOf(delivery), delivery.getShiftID());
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
        Truck truck = truckManager.findTruckByLicensePlate(licensePlate);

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
            if (!mayDrive(driverName, truck)) {
                newDriver = deliveryRepository.getAvailableDrivers(delivery.getSource(), weekOf(delivery), delivery.getShiftID())
                        .stream().filter(driver -> mayDrive(driver, truck)).findFirst().orElse(null);
                if (newDriver == null) {
                    return Status.driverMismatch;
                }
            }
        }

        boolean keepsItsTruck = truck.equals(delivery.getTruck());
        if (!keepsItsTruck && !truckManager.bookTruck(licensePlate, weekOf(delivery), delivery.getShiftID(), deliveryId)) {
            return Status.truckUnavailable;
        }

        // updating old truck schedule
        if (!keepsItsTruck) releaseTruck(delivery);
        delivery.setTruck(truck);

        if (newDriver != null) {
            releaseDriver(delivery);
            if (!deliveryRepository.bookDriver(delivery.getSource(), weekOf(delivery), delivery.getShiftID(), newDriver)) {
                throw new DeliveryException("The driver was booked by another delivery");
            }
            delivery.setDriver(newDriver);
        }

        deliveryRepository.updateDelivery(delivery);
        return Status.success;
    }

    private void releaseTruck(Delivery delivery) {
        if (delivery.getTruck() == null) return;
        truckManager.releaseTruck(delivery.getTruck().getLicensePlate(), weekOf(delivery), delivery.getShiftID(), delivery.getDeliveryID());
    }

    private void releaseDriver(Delivery delivery) {
        if (delivery.getDriver() == null) return;
        deliveryRepository.releaseDriver(delivery.getSource(), weekOf(delivery), delivery.getShiftID(), delivery.getDriver());
    }

    private Status setDriverToDelivery(Delivery delivery, String driver) throws SQLException {
        if (driver == null || delivery == null) {
            return Status.failure;
        }

        delivery.setDriver(driver);
        delivery.setStatus(DeliveryStatus.assignedDriver);

        deliveryRepository.updateDelivery(delivery);

        return Status.success;
    }


    public Status assignDriverForDelivery(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (delivery == null) {
            return Status.failure;
        }

        int branchId = delivery.getSource();
        int shiftId = delivery.getShiftID();

        List<String> availableDriverNames = deliveryRepository.getAvailableDrivers(branchId, weekOf(delivery), shiftId);
        if (availableDriverNames.isEmpty()) {
            return Status.failure;
        }

        String selectedDriver = availableDriverNames.get(0);
        if (!deliveryRepository.bookDriver(branchId, weekOf(delivery), shiftId, selectedDriver)) {
            return Status.failure;
        }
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

        List<String> availableDrivers = deliveryRepository.getAvailableDrivers(branchId, weekOf(delivery), shiftID);
        return availableDrivers.isEmpty() ? Status.failure : Status.success;
    }




    public boolean isDeliveryUpdatable(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        return delivery != null && delivery.getStatus() == DeliveryStatus.planned;
    }


    public Status canSetSourceForDelivery(int deliveryId, int sourceAddress) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        ;
        Branch source = branchController.findBranchById(sourceAddress);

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
        Branch source = branchController.findBranchById(sourceId);

        delivery.setSource(sourceId);
        delivery.setSourceAdress(source.getCity());
        deliveryRepository.updateDelivery(delivery);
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

        LocalDate week = weekOf(delivery);
        shiftPlanner.requireAtLeast(delivery.getSource(), week, delivery.getShiftID(), Role.DRIVER, 1);

        Set<Integer> branchIds = new HashSet<>(Set.of(delivery.getSource()));
        delivery.getOrdersReports().forEach(order -> branchIds.add(order.getBranchId()));
        for (int branchId : branchIds) {
            shiftPlanner.requireAtLeast(branchId, week, delivery.getShiftID(), "StoreKeeper", 1);
        }
        delivery.setStatus(DeliveryStatus.locked);

        deliveryRepository.updateDelivery(delivery);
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
        if (delivery.getDeliveryDate() != null && delivery.getDeliveryDate().isAfter(LocalDate.now())) {
            throw new DeliveryException("The delivery is planned for " + delivery.getDeliveryDate());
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
        deliveryRepository.updateDelivery(delivery);

        for (OrderReport order : delivery.getOrdersReports()) {
            deliveryRequestRepository.updateOrderStatus(order.getBranchId(), order.getOrderId(), "SENT");
        }
        return Status.success;
    }

    /** Holds the delivery until the end of the transaction, so its state cannot change in between. */
    public Delivery lockDelivery(int deliveryId) throws Exception {
        Delivery delivery = deliveryRepository.lockDelivery(deliveryId);
        if (delivery == null) {
            throw BusinessException.notFound("Delivery " + deliveryId + " not found");
        }
        return delivery;
    }

    public record OrderKey(int branchId, int orderId) {}

    /**
     * Plans a complete delivery in one step: orders, date, shift, truck and driver.
     * The delivery starts at the source branch, so at least one order has to belong to it.
     */
    public int planDelivery(int sourceBranchId, LocalDate date, Shift.shiftType shiftType, List<OrderKey> orders,
                            String licensePlate, String driver) throws Exception {
        branchController.requireBranch(sourceBranchId);
        LocalDate today = LocalDate.now();
        LocalDate lastDay = Shift.currentWeekStart().plusDays(13);
        if (date.isBefore(today) || date.isAfter(lastDay)) {
            throw BusinessException.rule("A delivery can be planned from today until " + lastDay);
        }
        if (orders.stream().noneMatch(order -> order.branchId() == sourceBranchId)) {
            throw BusinessException.rule("At least one order must belong to the branch the delivery starts from");
        }

        Delivery delivery = new Delivery();
        delivery.setDeliveryDate(date);
        delivery.setShiftID(date.getDayOfWeek().getValue() % 7 * 2 + (shiftType == Shift.shiftType.morning ? 0 : 1));
        deliveryRepository.saveDelivery(delivery);
        int deliveryId = delivery.getDeliveryID();
        require(setSourceForDelivery(deliveryId, sourceBranchId));

        // The first order of a delivery belongs to its source branch
        List<OrderKey> sorted = orders.stream().distinct()
                .sorted(Comparator.comparing((OrderKey order) -> order.branchId() != sourceBranchId)
                        .thenComparing(OrderKey::branchId).thenComparing(OrderKey::orderId)).toList();
        for (OrderKey order : sorted) {
            addOrder(deliveryId, order.branchId(), order.orderId());
        }
        changeDriver(deliveryId, licensePlate, driver);
        return deliveryId;
    }

    /** Adds an order and checks that the supplier delivers on that day and that the truck can still carry the load. */
    public void addOrder(int deliveryId, int branchId, int orderId) throws Exception {
        String name = "Order " + orderId + " of branch " + branchId;
        Delivery delivery = getDeliveryById(deliveryId);
        DeliveryRequest order = deliveryRequestRepository.getSpecificDeliveryRequest(branchId, orderId);
        if (order == null) {
            throw BusinessException.notFound(name + " does not exist");
        }
        if (!order.isDeliverableOn(delivery.getDeliveryDate())) {
            throw BusinessException.rule(name + " cannot be delivered on " + delivery.getDeliveryDate() + ", its supplier does not supply on that day");
        }
        if (canAddOrderToDelivery(deliveryId, branchId, orderId) == Status.invalidOrderStatus) {
            throw BusinessException.conflict(name + " is already on a delivery");
        }
        require(canAddOrderToDelivery(deliveryId, branchId, orderId));
        require(addOrderToDelivery(deliveryId, branchId, orderId));
        requireCapacity(getDeliveryById(deliveryId));
    }

    private void requireCapacity(Delivery delivery) {
        Truck truck = delivery.getTruck();
        if (truck != null && !truck.canCarry(delivery.getOrdersWeight())) {
            throw overweight(truck, delivery.getOrdersWeight());
        }
    }

    private static BusinessException overweight(Truck truck, double weight) {
        return BusinessException.rule("%s can carry %.0f kg but the orders weigh %.0f kg".formatted(
                truck.getLicensePlate(), truck.getMaxWeight() - truck.getTruckWeight(), weight));
    }

    /** Books the chosen truck and driver and releases the ones they replace. */
    public void changeDriver(int deliveryId, String licensePlate, String driver) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (hasLeft(delivery)) {
            throw BusinessException.conflict("The delivery has already left");
        }
        Truck truck = truckManager.findTruckByLicensePlate(licensePlate);
        if (truck == null) {
            throw BusinessException.notFound("Truck " + licensePlate + " does not exist");
        }
        if (!truck.canCarry(delivery.getOrdersWeight())) {
            throw overweight(truck, delivery.getOrdersWeight());
        }
        LocalDate week = weekOf(delivery);
        int shiftId = delivery.getShiftID();
        if (shiftController.getDriversInShift(delivery.getSource(), week, shiftId).stream().noneMatch(d -> d.getName().equals(driver))) {
            throw BusinessException.rule(driver + " does not work as a driver in this shift");
        }
        if (!mayDrive(driver, truck)) {
            throw BusinessException.rule(driver + " does not hold the licence " + truck.getRequiredLicense() + " that " + licensePlate + " requires");
        }
        if (!truck.equals(delivery.getTruck())) {
            if (!truckManager.bookTruck(licensePlate, week, shiftId, deliveryId)) {
                throw BusinessException.conflict("Truck " + licensePlate + " is already booked in this shift");
            }
            releaseTruck(delivery);
        }
        if (!driver.equals(delivery.getDriver())) {
            if (!deliveryRepository.bookDriver(delivery.getSource(), week, shiftId, driver)) {
                throw BusinessException.conflict(driver + " already drives another delivery in this shift");
            }
            releaseDriver(delivery);
        }
        delivery.setTruck(truck);
        delivery.setDriver(driver);
        delivery.setStatus(DeliveryStatus.assignedDriver);
        deliveryRepository.updateDelivery(delivery);
    }

    /** A delivery that has not left can be cancelled. Its orders wait for another delivery. */
    public void cancelDelivery(int deliveryId) throws Exception {
        Delivery delivery = getDeliveryById(deliveryId);
        if (hasLeft(delivery)) {
            throw BusinessException.conflict("Only a delivery that has not left can be cancelled");
        }
        for (OrderReport order : delivery.getOrdersReports()) {
            deliveryRepository.deleteOrderReportById(order.getReportId());
            deliveryRequestRepository.updateOrderStatus(order.getBranchId(), order.getOrderId(), "WAIT");
        }
        releaseTruck(delivery);
        releaseDriver(delivery);
        delivery.setStatus(DeliveryStatus.cancelled);
        deliveryRepository.updateDelivery(delivery);
    }

    /** Turns an answer of the original rules into an error the API can explain. */
    public static void require(Status status) {
        switch (status) {
            case success -> { }
            case notFound, truckNotFound, itemNotFound -> throw BusinessException.notFound("Not found");
            case overWeight -> throw BusinessException.rule("The orders are too heavy for the truck");
            case truckUnavailable -> throw BusinessException.conflict("The truck is already booked in this shift");
            case driverMismatch -> throw BusinessException.rule("No free driver of this shift holds the required licence");
            case invalidOrderStatus -> throw BusinessException.conflict("The order is already on a delivery");
            case sourceMismatch -> throw BusinessException.rule("The first order must belong to the branch the delivery starts from");
            case cannotRemoveFirstSourceOrder -> throw BusinessException.rule("The first order of a delivery cannot be removed. Cancel the delivery instead");
            case noOrders -> throw BusinessException.conflict("No order of this branch is on its way");
            case ordersNotArrived -> throw BusinessException.conflict("Some orders have not arrived yet");
            case noEstimates -> throw BusinessException.rule("There are no weight estimates yet");
            default -> throw BusinessException.conflict("The delivery is not in a state that allows this");
        }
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
        deliveryRepository.updateDelivery(delivery);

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
        if (!deliveryRequestRepository.assignIfWaiting(branchId, orderId)) {
            return Status.invalidOrderStatus;
        }

        OrderReport report = new OrderReport(0, order.getSupplierId(), branchId, orderId, order.getTotalWeight(),
                branchController.findBranchById(branchId).getShippingArea());
        deliveryRepository.saveOrderReport(report, deliveryId);
        delivery.addOrderReport(report);


        deliveryRepository.updateDelivery(delivery);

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
        DeliveryRequest order = deliveryRequestRepository.getSpecificDeliveryRequest(branchId, orderId);
        OrderReport toRemove = delivery.getOrderReportByBranchAndOrder(branchId, orderId);

        if (toRemove == null) {
            return Status.failure;
        }
        delivery.removeSpecificOrder(order.getSupplierId(), branchId, orderId);

        deliveryRepository.deleteOrderReportById(toRemove.getReportId());

        deliveryRepository.updateDelivery(delivery);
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
            deliveryRepository.deleteOrderReportById(r.getReportId());
            deliveryRequestRepository.updateOrderStatus(r.getBranchId(), r.getOrderId(), "WAIT");
        }

        deliveryRepository.updateDelivery(delivery);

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