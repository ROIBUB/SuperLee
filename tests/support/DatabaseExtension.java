package support;

import DataLayer.BranchContext;
import config.DemoDataLoader;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Runs the tests against a temporary PostgreSQL container, never against the development database.
 * Every test starts from the demo data and works with branch 0 unless it chooses another branch.
 */
public class DatabaseExtension implements BeforeAllCallback, BeforeEachCallback, AfterEachCallback {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");
    private static JdbcTemplate jdbc;

    @Override
    public void beforeAll(ExtensionContext context) {
        if (POSTGRES.isRunning()) return;

        POSTGRES.start();
        System.setProperty("DB_HOST", POSTGRES.getHost());
        System.setProperty("DB_PORT", String.valueOf(POSTGRES.getFirstMappedPort()));
        System.setProperty("DB_NAME", POSTGRES.getDatabaseName());
        System.setProperty("DB_USER", POSTGRES.getUsername());
        System.setProperty("DB_PASSWORD", POSTGRES.getPassword());
        jdbc = new JdbcTemplate(new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        jdbc.execute("""
                DO $$ DECLARE tables text; extra text;
                BEGIN
                    FOR extra IN SELECT nspname FROM pg_namespace WHERE nspname ~ '^branch_[0-9]+$' AND nspname NOT IN ('branch_0', 'branch_1') LOOP
                        EXECUTE 'DROP SCHEMA ' || extra || ' CASCADE';
                    END LOOP;
                    SELECT string_agg(format('%I.%I', schemaname, tablename), ', ') INTO tables
                    FROM pg_tables WHERE schemaname IN ('branch_0', 'branch_1', 'deliveries', 'employees', 'operations');
                    EXECUTE 'TRUNCATE ' || tables || ' RESTART IDENTITY CASCADE';
                END $$""");
        SpringExtension.getApplicationContext(context).getBean(DemoDataLoader.class).loadIfEmpty();
        BranchContext.set(0);
    }

    @Override
    public void afterEach(ExtensionContext context) {
        BranchContext.set(null);
    }

    /** Direct access to the test database, outside the application and its transactions. */
    public static JdbcTemplate jdbc() {
        return jdbc;
    }
}
