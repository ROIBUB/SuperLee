package DataLayer.query;

import DomainLayer.BusinessException;
import DomainLayer.Shift;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static DataLayer.query.QueryRunner.params;
import static DataLayer.query.QueryRunner.pattern;

/** Deliveries, trucks and drivers of the whole chain. */
@Repository
public class DeliveryQueries {
    private static final String DELIVERIES = """
            SELECT * FROM (
                SELECT d.id, d.delivery_date, d.shift_id, d.branch_id AS source_branch_id, b.city AS source_city, d.truck_license AS truck,
                       d.driver_id AS driver, COALESCE(e.full_name, d.driver_id) AS driver_name, d.departure_time, d.arrival_time,
                       (SELECT COUNT(*) FROM deliveries.order_reports r WHERE r.delivery_id = d.id) AS order_count,
                       (SELECT COUNT(*) FROM deliveries.order_reports r JOIN deliveries.delivery_requests q USING (branch_id, order_id)
                        WHERE r.delivery_id = d.id AND q.status = 'ARRIVED') AS arrived_count,
                       (SELECT COALESCE(SUM(r.weight), 0) FROM deliveries.order_reports r WHERE r.delivery_id = d.id) AS orders_weight,
                       t.max_weight - t.truck_weight AS truck_capacity,
                       CASE d.status WHEN 'assignedDriver' THEN 'PLANNED' WHEN 'inProgress' THEN 'IN_TRANSIT' WHEN 'completed' THEN 'COMPLETED'
                                     WHEN 'cancelled' THEN 'CANCELLED' ELSE 'DRAFT' END AS status
                FROM deliveries.deliveries d
                LEFT JOIN employees.branches b ON b.branch_id = d.branch_id
                LEFT JOIN employees.employees e ON e.username = d.driver_id
                LEFT JOIN deliveries.trucks t ON t.license_plate = d.truck_license) deliveries
            """;

    private final QueryRunner queries;

    public DeliveryQueries(QueryRunner queries) {
        this.queries = queries;
    }

    public record DeliveryRow(int id, LocalDate deliveryDate, Integer shiftId, Integer sourceBranchId, String sourceCity, String truck, String driver,
                              String driverName, LocalTime departureTime, LocalTime arrivalTime, int orderCount, int arrivedCount,
                              double ordersWeight, Double truckCapacity, String status) {}

    public record DeliveryOrder(int branchId, String branchCity, int orderId, int supplierId, String supplierName, double weight, int shipmentArea, String status) {}

    public record DeliveryDetails(DeliveryRow delivery, List<DeliveryOrder> orders) {}

    public Page<DeliveryRow> findDeliveries(String search, String status, Integer branchId, LocalDate from, LocalDate to, PageRequest page) {
        return queries.page(DELIVERIES + """
                WHERE (CAST(:search AS text) IS NULL OR driver_name ILIKE :search OR truck ILIKE :search OR source_city ILIKE :search OR CAST(id AS text) ILIKE :search)
                  AND (CAST(:status AS text) IS NULL OR status = :status) AND (CAST(:branch AS integer) IS NULL OR source_branch_id = :branch)
                  AND (CAST(:from AS date) IS NULL OR delivery_date >= :from) AND (CAST(:to AS date) IS NULL OR delivery_date <= :to)""",
                params("search", pattern(search), "status", status, "branch", branchId, "from", from, "to", to), page, "id,desc", DeliveryRow.class);
    }

    public DeliveryDetails findDelivery(int id) {
        DeliveryRow delivery = queries.list(DELIVERIES + "WHERE id = :id", params("id", id), DeliveryRow.class).stream().findFirst()
                .orElseThrow(() -> BusinessException.notFound("Delivery " + id + " does not exist"));
        return new DeliveryDetails(delivery, queries.list("""
                SELECT r.branch_id, b.city AS branch_city, r.order_id, r.supplier_id, s.supplier_name, r.weight,
                       r.shipment_area_number AS shipment_area, q.status
                FROM deliveries.order_reports r JOIN deliveries.delivery_requests q USING (branch_id, order_id)
                JOIN employees.branches b ON b.branch_id = r.branch_id
                LEFT JOIN\s""" + suppliers() + " s ON s.branch_id = r.branch_id AND s.supplier_id = r.supplier_id WHERE r.delivery_id = :id ORDER BY r.report_id",
                params("id", id), DeliveryOrder.class));
    }

    private String suppliers() {
        return queries.allBranches("suppliers", "supplier_id, supplier_name");
    }

    private record RequestRow(int branchId, String branchCity, int orderId, int supplierId, String supplierName, Integer shipmentArea,
                              LocalDate supplyDate, String supplyDays, double weight, String type) {}

    /** An order that waits for a delivery, with the days of this and next week on which its supplier can deliver. */
    public record WaitingOrder(int branchId, String branchCity, int orderId, int supplierId, String supplierName, Integer shipmentArea,
                               LocalDate supplyDate, double weight, String type, boolean overdue, List<LocalDate> possibleDates) {}

    public List<WaitingOrder> findWaitingOrders() {
        LocalDate today = LocalDate.now();
        LocalDate end = Shift.currentWeekStart().plusDays(14);
        return queries.list("""
                SELECT r.branch_id, b.city AS branch_city, r.order_id, r.supplier_id, s.supplier_name, r.shipment_area,
                       r.order_date AS supply_date, r.suppliers_supply_days AS supply_days, r.total_weight AS weight, r.order_type AS type
                FROM deliveries.delivery_requests r JOIN employees.branches b USING (branch_id)
                LEFT JOIN\s""" + suppliers() + " s ON s.branch_id = r.branch_id AND s.supplier_id = r.supplier_id WHERE r.status = 'WAIT' ORDER BY r.order_date, r.branch_id, r.order_id",
                params(), RequestRow.class).stream().map(r -> {
                    List<DayOfWeek> days = r.supplyDays() == null || r.supplyDays().isBlank() ? List.of()
                            : Stream.of(r.supplyDays().split(",")).map(day -> DayOfWeek.valueOf(day.strip())).toList();
                    List<LocalDate> dates = today.datesUntil(end).filter(date -> days.contains(date.getDayOfWeek())
                            && (r.supplyDate() == null || !r.supplyDate().isAfter(date))).toList();
                    return new WaitingOrder(r.branchId(), r.branchCity(), r.orderId(), r.supplierId(), r.supplierName(), r.shipmentArea(), r.supplyDate(),
                            r.weight(), r.type(), r.supplyDate() != null && r.supplyDate().isBefore(today), dates);
                }).toList();
    }

    public record TruckOption(String licensePlate, String model, String requiredLicense, double capacity, Integer bookedBy, int matchingDrivers) {}

    /** All trucks with the delivery that has booked them and the number of free drivers who may drive them. */
    public List<TruckOption> findTruckOptions(int branchId, LocalDate date, int shiftId) {
        return queries.list("""
                SELECT t.license_plate, t.model, t.required_license, t.max_weight - t.truck_weight AS capacity,
                       (SELECT s.assigned_delivery_id FROM deliveries.truck_schedule s WHERE s.license_plate = t.license_plate
                        AND s.week_start = :week AND s.shift_number = :shift AND s.status = 'Assigned') AS booked_by,
                       (SELECT COUNT(*) FROM employees.assigned_employees a JOIN employees.driver_licenses l USING (username)
                        WHERE a.branch_id = :branch AND a.week_start = :week AND a.shift_id = :shift AND a.role = 'Driver' AND l.license = t.required_license
                          AND NOT EXISTS (SELECT 1 FROM deliveries.driver_assignments d WHERE d.branch_id = a.branch_id AND d.week_start = a.week_start
                                          AND d.shift_num = a.shift_id AND d.driver_name = a.username AND d.assigned)) AS matching_drivers
                FROM deliveries.trucks t ORDER BY capacity, t.license_plate""", key(branchId, date, shiftId), TruckOption.class);
    }

    public record DriverOption(String username, String fullName, String licenses, boolean booked) {}

    /** Drivers who work in the shift and hold the licence of the truck. */
    public List<DriverOption> findDriverOptions(int branchId, LocalDate date, int shiftId, String licensePlate) {
        Map<String, Object> key = key(branchId, date, shiftId);
        key.put("truck", licensePlate);
        return queries.list("""
                SELECT e.username, COALESCE(e.full_name, e.username) AS full_name,
                       (SELECT string_agg(l.license, ',' ORDER BY l.license) FROM employees.driver_licenses l WHERE l.username = e.username) AS licenses,
                       EXISTS (SELECT 1 FROM deliveries.driver_assignments d WHERE d.branch_id = a.branch_id AND d.week_start = a.week_start
                               AND d.shift_num = a.shift_id AND d.driver_name = a.username AND d.assigned) AS booked
                FROM employees.assigned_employees a JOIN employees.employees e USING (username)
                WHERE a.branch_id = :branch AND a.week_start = :week AND a.shift_id = :shift AND a.role = 'Driver'
                  AND EXISTS (SELECT 1 FROM deliveries.trucks t JOIN employees.driver_licenses l ON l.license = t.required_license
                              WHERE t.license_plate = :truck AND l.username = a.username)
                ORDER BY booked, full_name""", key, DriverOption.class);
    }

    private static Map<String, Object> key(int branchId, LocalDate date, int shiftId) {
        return params("branch", branchId, "week", date.minusDays(date.getDayOfWeek().getValue() % 7), "shift", shiftId);
    }

    public record TruckRow(String licensePlate, String model, String requiredLicense, double truckWeight, double maxWeight, double capacity, int openDeliveries, LocalDate nextDelivery) {}

    public List<TruckRow> findTrucks() {
        return queries.list("""
                SELECT t.license_plate, t.model, t.required_license, t.truck_weight, t.max_weight, t.max_weight - t.truck_weight AS capacity,
                       COUNT(d.id) AS open_deliveries, MIN(d.delivery_date) AS next_delivery
                FROM deliveries.trucks t LEFT JOIN deliveries.deliveries d ON d.truck_license = t.license_plate AND d.status NOT IN ('completed', 'cancelled')
                GROUP BY t.license_plate ORDER BY t.license_plate""", params(), TruckRow.class);
    }

    public record DriverRow(String username, String fullName, int branchId, String branchCity, String licenses, int shiftsThisWeek, int shiftsNextWeek, int openDeliveries) {}

    public List<DriverRow> findDrivers() {
        LocalDate week = Shift.currentWeekStart();
        return queries.list("""
                SELECT e.username, COALESCE(e.full_name, e.username) AS full_name, e.branch_id, b.city AS branch_city,
                       (SELECT string_agg(l.license, ',' ORDER BY l.license) FROM employees.driver_licenses l WHERE l.username = e.username) AS licenses,
                       (SELECT COUNT(*) FROM employees.assigned_employees a WHERE a.username = e.username AND a.role = 'Driver' AND a.week_start = :week) AS shifts_this_week,
                       (SELECT COUNT(*) FROM employees.assigned_employees a WHERE a.username = e.username AND a.role = 'Driver' AND a.week_start = :next) AS shifts_next_week,
                       (SELECT COUNT(*) FROM deliveries.deliveries d WHERE d.driver_id = e.username AND d.status NOT IN ('completed', 'cancelled')) AS open_deliveries
                FROM employees.employees e JOIN employees.employee_roles r ON r.username = e.username AND r.role = 'Driver'
                LEFT JOIN employees.branches b ON b.branch_id = e.branch_id
                WHERE e.fired_date IS NULL ORDER BY e.branch_id, full_name""", params("week", week, "next", week.plusWeeks(1)), DriverRow.class);
    }
}
