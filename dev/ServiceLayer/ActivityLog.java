package ServiceLayer;

import DataLayer.BranchContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Records who changed what. Entries are part of the transaction, so a rejected change leaves no entry. */
@Component
public class ActivityLog {
    public enum Module {
        EMPLOYEES, SHIFTS, INVENTORY, SUPPLIERS, ORDERS, DELIVERIES;

        /** Stock, suppliers and orders belong to one branch, the rest to the whole chain. */
        boolean isPerBranch() {
            return this == INVENTORY || this == SUPPLIERS || this == ORDERS;
        }
    }

    private final JdbcClient jdbc;

    public ActivityLog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void log(Module module, Object entityId, String summary) {
        Authentication user = SecurityContextHolder.getContext().getAuthentication();
        jdbc.sql("INSERT INTO operations.activity_log (username, branch_id, module, entity_id, summary) VALUES (?, ?, ?, ?, ?)")
                .params(user == null ? "system" : name(user), module.isPerBranch() ? BranchContext.get() : null, module.name(),
                        entityId == null ? null : entityId.toString(), summary).update();
    }

    /** The city of a branch, so that the texts of the log do not show branch numbers. */
    public String city(int branchId) {
        return jdbc.sql("SELECT city FROM employees.branches WHERE branch_id = ?").params(branchId).query(String.class).optional().orElse("branch " + branchId);
    }

    private static String name(Authentication user) {
        return user.getPrincipal() instanceof ServiceLayer.account.Account account ? account.username() : user.getName();
    }
}
