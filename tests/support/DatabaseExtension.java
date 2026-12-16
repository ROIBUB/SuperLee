package support;

import DataLayer.DatabaseConnector;
import DomainLayer.BranchController;
import DomainLayer.DeliveryManager;
import DomainLayer.EmployeeController;
import DomainLayer.ShiftController;
import DomainLayer.TruckManager;
import DomainLayer.repository.inventoryRepo.CategoryRepository;
import config.DatabaseMigrator;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Runs the tests against a temporary PostgreSQL container, never against the development database.
 * Every test starts from the demo data and from fresh singletons, so tests do not affect each other.
 */
public class DatabaseExtension implements BeforeAllCallback, BeforeEachCallback {

    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Override
    public void beforeAll(ExtensionContext context) {
        if (POSTGRES.isRunning()) return;

        POSTGRES.start();
        System.setProperty("DB_HOST", POSTGRES.getHost());
        System.setProperty("DB_PORT", String.valueOf(POSTGRES.getFirstMappedPort()));
        System.setProperty("DB_NAME", POSTGRES.getDatabaseName());
        System.setProperty("DB_USER", POSTGRES.getUsername());
        System.setProperty("DB_PASSWORD", POSTGRES.getPassword());

        DatabaseConnector.initialize("db_shared.properties");
        DatabaseMigrator.migrate(DatabaseConnector.getDataSource());
    }

    @Override
    public void beforeEach(ExtensionContext context) throws Exception {
        jdbc().execute("""
                DO $$ DECLARE tables text;
                BEGIN
                    SELECT string_agg(format('%I.%I', schemaname, tablename), ', ') INTO tables
                    FROM pg_tables WHERE schemaname IN ('branch_0', 'branch_1', 'deliveries', 'employees');
                    EXECUTE 'TRUNCATE ' || tables || ' RESTART IDENTITY CASCADE';
                END $$""");
        DatabaseMigrator.loadDemoData(DatabaseConnector.getDataSource());
        resetSingletons();
        if (AnnotatedElementUtils.hasAnnotation(context.getRequiredTestClass(), SpringBootTest.class)) {
            // The Spring context is shared by the tests and caches the category tree
            SpringExtension.getApplicationContext(context).getBean(CategoryRepository.class).reloadTree();
        }
    }

    /** Drops the in-memory state, as if the application was restarted. */
    public static void resetSingletons() {
        for (Class<?> singleton : new Class<?>[]{DeliveryManager.class, TruckManager.class, ShiftController.class,
                BranchController.class, EmployeeController.class}) {
            ReflectionTestUtils.setField(singleton, "instance", null);
        }
    }

    public static JdbcTemplate jdbc() {
        return new JdbcTemplate(DatabaseConnector.getDataSource());
    }
}
