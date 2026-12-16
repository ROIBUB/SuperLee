package config;

import DomainLayer.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * A new installation without demo data has nobody who could log in. This creates the first branch and an
 * HR administrator from environment variables, once, while the database has no employees.
 */
@Component
public class BootstrapAdmin {
    private static final Logger log = LoggerFactory.getLogger(BootstrapAdmin.class);

    private final JdbcTemplate jdbc;
    private final String username;
    private final String password;
    private final String city;

    public BootstrapAdmin(JdbcTemplate jdbc, @Value("${superlee.bootstrap.username:}") String username,
                          @Value("${superlee.bootstrap.password:}") String password,
                          @Value("${superlee.bootstrap.city:Head Office}") String city) {
        this.jdbc = jdbc;
        this.username = username;
        this.password = password;
        this.city = city;
    }

    @Transactional
    public void createIfNobodyExists() {
        if (username.isBlank() || jdbc.queryForObject("SELECT COUNT(*) FROM employees.employees", Integer.class) > 0) {
            return;
        }
        if (password.length() < 12) {
            throw new IllegalStateException("ADMIN_PASSWORD must have at least 12 characters");
        }
        jdbc.update("""
                INSERT INTO employees.branches (branch_id, city, shipping_area, phone, contact_name) VALUES (0, ?, 1, '', ?)
                ON CONFLICT DO NOTHING""", city, username);
        jdbc.update("""
                INSERT INTO employees.employees (username, password, branch_id, is_logged_in, is_shift_manager, is_hr_manager,
                                                 hourly_salary, start_contract, end_contract)
                VALUES (?, ?, 0, false, false, true, 50, CURRENT_DATE, CURRENT_DATE + 3650)""", username, PasswordHasher.hash(password));
        jdbc.update("INSERT INTO employees.employee_roles (username, role) VALUES (?, 'HrManager'), (?, 'StoreManager'), (?, 'DriverManager')",
                username, username, username);
        log.info("The first administrator account was created");
    }
}
