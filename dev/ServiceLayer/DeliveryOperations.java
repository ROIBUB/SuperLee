package ServiceLayer;

import DomainLayer.BusinessException;
import DomainLayer.Delivery;
import DomainLayer.DeliveryManager;
import DomainLayer.DeliveryManager.OrderKey;
import DomainLayer.DeliveryStatus;
import DomainLayer.LicenseType;
import DomainLayer.Shift;
import DomainLayer.Status;
import DomainLayer.TruckManager;
import ServiceLayer.ActivityLog.Module;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Changes to deliveries and trucks, made through the API. Every change of a delivery locks it first. */
@Service
@Transactional(rollbackFor = Exception.class)
public class DeliveryOperations {
    private final DeliveryManager deliveries;
    private final TruckManager trucks;
    private final JdbcClient jdbc;
    private final ActivityLog activity;

    public DeliveryOperations(DeliveryManager deliveries, TruckManager trucks, JdbcClient jdbc, ActivityLog activity) {
        this.deliveries = deliveries;
        this.trucks = trucks;
        this.jdbc = jdbc;
        this.activity = activity;
    }

    public int plan(int sourceBranchId, LocalDate date, Shift.shiftType shift, List<OrderKey> orders, String truck, String driver) throws Exception {
        int id = deliveries.planDelivery(sourceBranchId, date, shift, orders, truck, driver);
        activity.log(Module.DELIVERIES, id, "Planned delivery " + id + " for " + date + " (" + shift + ")");
        return id;
    }

    public void addOrder(int id, int branchId, int orderId) throws Exception {
        requireNotLeft(id);
        deliveries.addOrder(id, branchId, orderId);
        activity.log(Module.DELIVERIES, id, "Added order " + orderId + " to delivery " + id);
    }

    public void removeOrder(int id, int branchId, int orderId) throws Exception {
        requireNotLeft(id);
        DeliveryManager.require(deliveries.canRemoveOrderFromDelivery(id, branchId, orderId));
        deliveries.removeOrderFromDelivery(id, branchId, orderId);
        activity.log(Module.DELIVERIES, id, "Removed order " + orderId + " from delivery " + id);
    }

    public void changeDriver(int id, String truck, String driver) throws Exception {
        requireNotLeft(id);
        deliveries.changeDriver(id, truck, driver);
        activity.log(Module.DELIVERIES, id, "Changed the truck or driver of delivery " + id);
    }

    public void dispatch(int id) throws Exception {
        requireNotLeft(id);
        DeliveryManager.require(deliveries.canBeDispatchDelivery(id));
        deliveries.dispatchDelivery(id);
        activity.log(Module.DELIVERIES, id, "Delivery " + id + " left");
    }

    public void reportArrival(int id, int branchId) throws Exception {
        requireOnTheWay(id);
        DeliveryManager.require(deliveries.canReportArrival(id, branchId));
        deliveries.reportArrival(id, branchId);
        activity.log(Module.DELIVERIES, id, "Delivery " + id + " arrived in " + activity.city(branchId));
    }

    public void complete(int id) throws Exception {
        requireOnTheWay(id);
        DeliveryManager.require(deliveries.canCompleteDelivery(id));
        deliveries.completeDelivery(id);
        activity.log(Module.DELIVERIES, id, "Completed delivery " + id);
    }

    public void cancel(int id) throws Exception {
        deliveries.lockDelivery(id);
        deliveries.cancelDelivery(id);
        activity.log(Module.DELIVERIES, id, "Cancelled delivery " + id);
    }

    private void requireNotLeft(int id) throws Exception {
        DeliveryStatus status = deliveries.lockDelivery(id).getStatus();
        if (status == DeliveryStatus.inProgress || status == DeliveryStatus.completed || status == DeliveryStatus.cancelled) {
            throw BusinessException.conflict("The delivery can no longer be changed");
        }
    }

    private void requireOnTheWay(int id) throws Exception {
        Delivery delivery = deliveries.lockDelivery(id);
        if (delivery.getStatus() != DeliveryStatus.inProgress) {
            throw BusinessException.conflict("The delivery is not on its way");
        }
    }

    /** Orders of today that nobody could deliver wait for the next supply day. */
    public void postponeWaitingOrders() {
        if (deliveries.canDelayOrdersForNextSupplierDay() != Status.success) {
            throw BusinessException.conflict("No order waits for a delivery today");
        }
        DeliveryManager.require(deliveries.delayOrdersForNextSupplierDay());
        activity.log(Module.DELIVERIES, null, "Postponed the waiting orders to the next supply day");
    }

    /** Raises the number of drivers next week to what the periodic orders are expected to weigh. */
    public void requestDrivers() throws Exception {
        DeliveryManager.require(trucks.canSendShifts());
        trucks.sendShifts();
        activity.log(Module.DELIVERIES, null, "Requested drivers for the expected load of next week");
    }

    public void addTruck(String licensePlate, String model, LicenseType requiredLicense, double truckWeight, double maxWeight) throws Exception {
        if (trucks.findTruckByLicensePlate(licensePlate) != null) {
            throw BusinessException.conflict("A truck with the plate " + licensePlate + " already exists");
        }
        if (maxWeight <= truckWeight) {
            throw BusinessException.rule("The maximum weight must be higher than the weight of the empty truck");
        }
        DeliveryManager.require(trucks.createTruck(licensePlate, requiredLicense.name(), truckWeight, maxWeight, false, model));
        activity.log(Module.DELIVERIES, licensePlate, "Added the truck " + licensePlate);
    }

    public void removeTruck(String licensePlate) throws Exception {
        if (jdbc.sql("SELECT EXISTS (SELECT 1 FROM deliveries.deliveries WHERE truck_license = ?)").param(licensePlate).query(Boolean.class).single()) {
            throw BusinessException.conflict("This truck is part of the delivery history and cannot be removed");
        }
        DeliveryManager.require(trucks.removeTruck(licensePlate));
        activity.log(Module.DELIVERIES, licensePlate, "Removed the truck " + licensePlate);
    }
}
