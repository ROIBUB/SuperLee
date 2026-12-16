package config;

import DataLayer.DatabaseConnector;
import org.flywaydb.core.Flyway;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StreamUtils;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Brings the database schema up to date and, when requested, fills an empty database with demo data.
 */
public class DatabaseMigrator {

    private DatabaseMigrator() {}

    public static void prepareDatabase(DataSource dataSource) throws IOException {
        migrate(dataSource);
        if (Boolean.parseBoolean(DatabaseConnector.getSetting("DB_DEMO_DATA"))) {
            loadDemoData(dataSource);
        }
    }

    public static void migrate(DataSource dataSource) {
        Flyway.configure()
                .dataSource(dataSource)
                .defaultSchema("public")
                .locations("classpath:db/migration")
                .load()
                .migrate();
    }

    /** Does nothing if the database already has branches. Returns whether the data was loaded. */
    public static boolean loadDemoData(DataSource dataSource) throws IOException {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        Integer branches = jdbc.queryForObject("SELECT COUNT(*) FROM employees.branches", Integer.class);
        if (branches != null && branches > 0) return false;

        ClassPathResource script = new ClassPathResource("db/demo/demo_data.sql");
        // One multi-statement call, which PostgreSQL runs as a single transaction
        jdbc.execute(StreamUtils.copyToString(script.getInputStream(), StandardCharsets.UTF_8));
        return true;
    }
}
