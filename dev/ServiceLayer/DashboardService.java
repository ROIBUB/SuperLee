package ServiceLayer;

import ServiceLayer.account.Account;
import ServiceLayer.account.Permission;
import DataLayer.query.ProductQueries;
import DataLayer.query.ProductQueries.ShortageRow;
import DataLayer.query.QueryRunner;
import DataLayer.query.ShiftQueries;
import DataLayer.query.ShiftQueries.MyShift;
import ServiceLayer.NotificationService.Notification;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static DataLayer.query.QueryRunner.params;

/** The numbers of the dashboard. A section the user may not see is null. */
@Service
public class DashboardService {
    private static final int TREND_DAYS = 14;

    private final QueryRunner queries;
    private final ProductQueries products;
    private final ShiftQueries shifts;
    private final NotificationService notifications;

    public DashboardService(QueryRunner queries, ProductQueries products, ShiftQueries shifts, NotificationService notifications) {
        this.queries = queries;
        this.products = products;
        this.shifts = shifts;
        this.notifications = notifications;
    }

    public record Kpis(Integer activeEmployees, Integer lowStockProducts, Integer openPurchaseOrders, Integer scheduledDeliveries) {}

    public record TrendPoint(LocalDate date, int received, int sold) {}

    public record StatusCount(String status, int count) {}

    public record UpcomingShift(int branchId, String branchCity, LocalDate weekStart, int shiftId, LocalDate date, String shiftType, int assigned, int required) {}

    public record Activity(long id, Instant occurredAt, String username, String fullName, String module, String entityId, String summary) {}

    public record Dashboard(Kpis kpis, List<TrendPoint> inventoryTrend, List<StatusCount> deliveryStatus, List<UpcomingShift> upcomingShifts,
                            List<MyShift> myShifts, List<Activity> recentActivity, List<Notification> pendingActions, List<ShortageRow> inventoryAlerts) {}

    public Dashboard load(Account user) {
        boolean stock = user.may(Permission.PRODUCTS_VIEW);
        boolean deliveries = user.may(Permission.DELIVERIES_MANAGE);
        boolean staff = user.may(Permission.SHIFTS_MANAGE);
        return new Dashboard(
                new Kpis(user.may(Permission.EMPLOYEES_MANAGE)
                        ? count("SELECT COUNT(*) FROM employees.employees WHERE fired_date IS NULL") : null,
                        stock ? count("SELECT COUNT(*) FROM products WHERE quantity_in_store + quantity_in_warehouse <= min_quantity") : null,
                        user.may(Permission.ORDERS_RECEIVE) ? count("SELECT COUNT(*) FROM supply_orders WHERE order_status = 'Ordered' AND order_type <> 'TEMPLATE'") : null,
                        deliveries ? count("SELECT COUNT(*) FROM deliveries.deliveries WHERE status NOT IN ('completed', 'cancelled')") : null),
                stock ? inventoryTrend() : null,
                deliveries ? deliveryStatus() : null,
                staff ? upcomingShifts() : null,
                shifts.findShiftsOf(user.username(), LocalDate.now(), LocalDate.now().plusDays(14)),
                recentActivity(user),
                notifications.findFor(user),
                stock ? products.findShortages().stream().limit(6).toList() : null);
    }

    private int count(String sql) {
        return queries.one(sql, params(), Integer.class);
    }

    /** Units that came in and units that were sold, for every day, also days without any. */
    private List<TrendPoint> inventoryTrend() {
        return queries.list("""
                SELECT day::date AS date,
                       (SELECT COALESCE(SUM(l.quantity), 0) FROM supply_orders o JOIN supply_order_lines l USING (order_id)
                        WHERE o.order_status = 'Received' AND o.arrival_date = day::date) AS received,
                       (SELECT COALESCE(SUM(l.quantity), 0) FROM sale_orders o JOIN sale_order_lines l USING (order_id) WHERE o.order_date = day::date) AS sold
                FROM generate_series(CURRENT_DATE - :days + 1, CURRENT_DATE, interval '1 day') day ORDER BY day""", params("days", TREND_DAYS), TrendPoint.class);
    }

    private List<StatusCount> deliveryStatus() {
        return queries.list("""
                SELECT CASE status WHEN 'assignedDriver' THEN 'PLANNED' WHEN 'inProgress' THEN 'IN_TRANSIT' WHEN 'completed' THEN 'COMPLETED'
                                   WHEN 'cancelled' THEN 'CANCELLED' ELSE 'DRAFT' END AS status, COUNT(*) AS count
                FROM deliveries.deliveries GROUP BY 1 ORDER BY 1""", params(), StatusCount.class);
    }

    private List<UpcomingShift> upcomingShifts() {
        return queries.list("""
                SELECT s.branch_id, b.city AS branch_city, s.week_start, s.shift_id, s.date, s.shift_type,
                       (SELECT COUNT(*) FROM employees.assigned_employees a WHERE (a.branch_id, a.week_start, a.shift_id) = (s.branch_id, s.week_start, s.shift_id)) AS assigned,
                       (SELECT COALESCE(SUM(r.required_amount), 0) FROM employees.shift_requirements r
                        WHERE (r.branch_id, r.week_start, r.shift_id) = (s.branch_id, s.week_start, s.shift_id)) AS required
                FROM employees.shifts s JOIN employees.branches b USING (branch_id)
                WHERE s.date >= CURRENT_DATE AND NOT COALESCE(s.is_vacation, false) AND (s.date > CURRENT_DATE OR s.end_time > LOCALTIME)
                ORDER BY s.date, s.shift_id, s.branch_id LIMIT 6""", params(), UpcomingShift.class);
    }

    private List<Activity> recentActivity(Account user) {
        List<String> modules = new ArrayList<>();
        if (user.may(Permission.EMPLOYEES_MANAGE)) modules.add("EMPLOYEES");
        if (user.may(Permission.SHIFTS_MANAGE)) modules.add("SHIFTS");
        if (user.may(Permission.PRODUCTS_VIEW)) modules.add("INVENTORY");
        if (user.may(Permission.SUPPLIERS_MANAGE)) modules.add("SUPPLIERS");
        if (user.may(Permission.ORDERS_RECEIVE)) modules.add("ORDERS");
        if (user.may(Permission.DELIVERIES_MANAGE)) modules.add("DELIVERIES");
        return queries.list("""
                SELECT a.id, a.occurred_at, a.username, COALESCE(e.full_name, a.username) AS full_name, a.module, a.entity_id, a.summary
                FROM operations.activity_log a LEFT JOIN employees.employees e USING (username)
                WHERE a.module = ANY (:modules) AND (a.branch_id IS NULL OR a.branch_id = :branch)
                ORDER BY a.occurred_at DESC, a.id DESC LIMIT 8""", params("modules", modules.toArray(String[]::new), "branch", user.branchId()), Activity.class);
    }
}
