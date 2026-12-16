package ServiceLayer.account;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Repository
public class AccountDao {
    private final JdbcClient jdbc;

    public AccountDao(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Only people who still work here have an account. */
    public Optional<Account> findActive(String username) {
        return jdbc.sql("""
                SELECT e.username, COALESCE(e.full_name, e.username) AS full_name, e.branch_id, b.city, e.is_demo,
                       (SELECT string_agg(r.role, ',' ORDER BY r.role) FROM employees.employee_roles r WHERE r.username = e.username) AS roles
                FROM employees.employees e JOIN employees.branches b USING (branch_id)
                WHERE e.username = ? AND e.fired_date IS NULL""").param(username)
                .query((rs, i) -> {
                    List<String> roles = rs.getString("roles") == null ? List.of() : List.of(rs.getString("roles").split(","));
                    return new Account(rs.getString("username"), rs.getString("full_name"), rs.getInt("branch_id"), rs.getString("city"),
                            roles, Permission.of(roles), rs.getBoolean("is_demo"));
                }).optional();
    }

    public Optional<String> findPasswordHash(String username) {
        return jdbc.sql("SELECT password FROM employees.employees WHERE username = ? AND fired_date IS NULL").param(username).query(String.class).optional();
    }

    public void saveRefreshToken(String tokenHash, String username, Duration validity) {
        jdbc.sql("DELETE FROM employees.refresh_tokens WHERE expires_at < now()").update();
        jdbc.sql("INSERT INTO employees.refresh_tokens (token_hash, username, expires_at) VALUES (?, ?, now() + make_interval(secs => ?))")
                .params(tokenHash, username, validity.toSeconds()).update();
    }

    public Optional<String> findRefreshTokenOwner(String tokenHash) {
        return jdbc.sql("SELECT username FROM employees.refresh_tokens WHERE token_hash = ? AND expires_at > now()").param(tokenHash).query(String.class).optional();
    }

    public void deleteRefreshToken(String tokenHash) {
        jdbc.sql("DELETE FROM employees.refresh_tokens WHERE token_hash = ?").param(tokenHash).update();
    }

    /** Ends all sessions of a user. */
    public void deleteRefreshTokens(String username) {
        jdbc.sql("DELETE FROM employees.refresh_tokens WHERE username = ?").param(username).update();
    }
}
