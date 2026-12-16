package ServiceLayer;

import ServiceLayer.account.Account;
import ServiceLayer.account.Permission;
import DataLayer.query.QueryRunner;
import DomainLayer.Shift;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static DataLayer.query.QueryRunner.params;

/**
 * Notifications describe the current state of the data. Reading them compares the open notifications
 * with that state: new problems are added and solved ones disappear for everybody.
 */
@Service
@Transactional
public class NotificationService {
    private final JdbcClient jdbc;
    private final QueryRunner queries;

    public NotificationService(JdbcClient jdbc, QueryRunner queries) {
        this.jdbc = jdbc;
        this.queries = queries;
    }

    private enum Type {
        LOW_STOCK(Permission.SHORTAGES_MANAGE, true),
        ORDER_ARRIVED(Permission.ORDERS_RECEIVE, true),
        UNASSIGNED_DELIVERY(Permission.DELIVERIES_MANAGE, false),
        DELIVERY_OVERDUE(Permission.DELIVERIES_MANAGE, false),
        SCHEDULE_UNPUBLISHED(Permission.SHIFTS_MANAGE, false);

        private final Permission audience;
        private final boolean perBranch;

        Type(Permission audience, boolean perBranch) {
            this.audience = audience;
            this.perBranch = perBranch;
        }
    }

    public record Notification(long id, String type, String title, String message, String link, Instant createdAt, boolean unread, String branchCity) {}

    /** A fact about the data. The amount tells whether a known problem has grown. */
    private record Finding(String type, String subject, int branchId, String title, String message, String link, int amount) {}

    public List<Notification> findFor(Account user) {
        synchronize();
        return jdbc.sql("""
                SELECT n.id, n.type, n.title, n.message, n.link, n.created_at, r.username IS NULL AS unread, b.city
                FROM operations.notifications n
                LEFT JOIN employees.branches b ON b.branch_id = n.branch_id
                LEFT JOIN operations.notification_reads r ON r.notification_id = n.id AND r.username = :username
                WHERE n.resolved_at IS NULL AND (n.type = ANY (:chain) OR (n.type = ANY (:own) AND n.branch_id = :branch))
                ORDER BY unread DESC, n.created_at DESC, n.id DESC""")
                .params(params("username", user.username(), "chain", types(user, false), "own", types(user, true), "branch", user.branchId()))
                .query((rs, i) -> new Notification(rs.getLong("id"), rs.getString("type"), rs.getString("title"), rs.getString("message"),
                        rs.getString("link"), rs.getTimestamp("created_at").toInstant(), rs.getBoolean("unread"), rs.getString("city"))).list();
    }

    private static String[] types(Account user, boolean perBranch) {
        return Arrays.stream(Type.values()).filter(type -> type.perBranch == perBranch && user.may(type.audience)).map(Enum::name).toArray(String[]::new);
    }

    /** Marks the given notifications as read. Notifications the user cannot see are ignored. */
    public void markRead(Account user, Set<Long> ids) {
        for (Notification notification : findFor(user)) {
            if (notification.unread() && (ids == null || ids.contains(notification.id()))) {
                jdbc.sql("INSERT INTO operations.notification_reads (notification_id, username) VALUES (?, ?) ON CONFLICT DO NOTHING")
                        .params(notification.id(), user.username()).update();
            }
        }
    }

    private void synchronize() {
        // One synchronisation at a time. Others read what it has written
        jdbc.sql("SELECT pg_advisory_xact_lock(7421)").query(rs -> {});
        List<Finding> findings = findCurrentState();
        for (Finding f : findings) {
            jdbc.sql("""
                    DELETE FROM operations.notification_reads WHERE notification_id IN
                        (SELECT id FROM operations.notifications WHERE type = ? AND subject = ? AND resolved_at IS NULL AND amount < ?)""")
                    .params(f.type(), f.subject(), f.amount()).update();
            jdbc.sql("""
                    INSERT INTO operations.notifications AS n (type, subject, branch_id, title, message, link, amount) VALUES (?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT (type, subject) WHERE resolved_at IS NULL
                    DO UPDATE SET message = EXCLUDED.message, amount = EXCLUDED.amount WHERE n.amount <> EXCLUDED.amount""")
                    .params(f.type(), f.subject(), f.branchId(), f.title(), f.message(), f.link(), f.amount()).update();
        }
        jdbc.sql("UPDATE operations.notifications SET resolved_at = now() WHERE resolved_at IS NULL AND NOT (type || ':' || subject = ANY (:open))")
                .param("open", findings.stream().map(f -> f.type() + ":" + f.subject()).toArray(String[]::new)).update();
    }

    private List<Finding> findCurrentState() {
        List<Finding> findings = new ArrayList<>();
        if (queries.branchIds().isEmpty()) {
            return findings;
        }
        findings.addAll(queries.list("""
                SELECT 'LOW_STOCK' AS type, 'branch-' || branch_id AS subject, branch_id, 'Products are low on stock' AS title,
                       COUNT(*) || ' products reached their minimum quantity' AS message, '/inventory/shortages' AS link, COUNT(*) AS amount
                FROM\s""" + queries.allBranches("products", "quantity_in_store + quantity_in_warehouse AS total, min_quantity") + """
                 p WHERE total <= min_quantity GROUP BY branch_id""", params(), Finding.class));
        findings.addAll(queries.list("""
                SELECT 'ORDER_ARRIVED' AS type, 'order-' || r.branch_id || '-' || r.order_id AS subject, r.branch_id, 'An order is ready to be received' AS title,
                       'Order ' || r.order_id || ' has arrived at the branch' AS message, '/orders/' || r.order_id AS link, 1 AS amount
                FROM deliveries.delivery_requests r JOIN\s""" + queries.allBranches("supply_orders", "order_id, order_status") + """
                 o USING (branch_id, order_id) WHERE r.status = 'ARRIVED' AND o.order_status = 'Ordered'""", params(), Finding.class));
        findings.addAll(queries.list("""
                SELECT 'UNASSIGNED_DELIVERY' AS type, 'branch-' || branch_id AS subject, branch_id, 'Orders need a delivery' AS title,
                       COUNT(*) || ' orders of ' || city || ' wait for a delivery' AS message, '/logistics/plan?branch=' || branch_id AS link, COUNT(*) AS amount
                FROM deliveries.delivery_requests JOIN employees.branches USING (branch_id)
                WHERE status = 'WAIT' AND order_date <= CURRENT_DATE GROUP BY branch_id, city""", params(), Finding.class));
        findings.addAll(queries.list("""
                SELECT 'DELIVERY_OVERDUE' AS type, 'delivery-' || id || '-' || status AS subject, COALESCE(branch_id, 0) AS branch_id,
                       CASE status WHEN 'inProgress' THEN 'A delivery is still open' ELSE 'A delivery did not leave' END AS title,
                       'Delivery ' || id || ' was planned for ' || delivery_date AS message, '/logistics/deliveries/' || id AS link, 1 AS amount
                FROM deliveries.deliveries WHERE delivery_date < CURRENT_DATE AND status NOT IN ('completed', 'cancelled')""", params(), Finding.class));
        LocalDate nextWeek = Shift.currentWeekStart().plusWeeks(1);
        findings.addAll(queries.list("""
                SELECT 'SCHEDULE_UNPUBLISHED' AS type, 'branch-' || branch_id || '-' || week_start AS subject, branch_id, 'Next week is not published' AS title,
                       'The schedule of ' || city || ' for the week of ' || week_start || ' is still a draft' AS message,
                       '/shifts?branch=' || branch_id || '&week=' || week_start AS link, 1 AS amount
                FROM employees.shifts JOIN employees.branches USING (branch_id)
                WHERE week_start = :week GROUP BY branch_id, city, week_start HAVING NOT bool_and(COALESCE(is_published, false))""",
                params("week", nextWeek), Finding.class));
        return findings;
    }
}
