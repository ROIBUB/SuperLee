package config;

import ServiceLayer.account.DemoProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Fills an empty database with fictitious demo data and restores it when the demo is reset.
 * The marker row shows that this database was created by the demo. Without it nothing is ever deleted.
 */
@Component
public class DemoDataLoader {
    private final JdbcTemplate jdbc;
    private final DemoProperties demo;

    public DemoDataLoader(JdbcTemplate jdbc, DemoProperties demo) {
        this.jdbc = jdbc;
        this.demo = demo;
    }

    /** Does nothing if the database already has branches. Returns whether the data was loaded. */
    @Transactional
    public boolean loadIfEmpty() {
        Integer branches = jdbc.queryForObject("SELECT COUNT(*) FROM employees.branches", Integer.class);
        if (branches != null && branches > 0) return false;

        load();
        jdbc.update("INSERT INTO operations.demo_marker DEFAULT VALUES");
        return true;
    }

    /** When the demo data was last loaded, or nothing if the demo did not create this database. */
    public Optional<Instant> loadedAt() {
        return jdbc.queryForList("SELECT loaded_at FROM operations.demo_marker", Timestamp.class).stream().map(Timestamp::toInstant).findFirst();
    }

    private void load() {
        String data = read("db/demo/demo_data.sql");
        if (!demo.showcase()) {
            jdbc.execute(data);
            return;
        }
        List<String[]> names = read("db/demo/demo_names.csv").lines().filter(line -> !line.startsWith("#")).map(line -> line.split(",", -1)).toList();
        for (String[] name : names) {
            data = data.replace("'" + name[0] + "'", "'" + name[1] + "'");
        }
        jdbc.execute(data);
        for (String[] name : names) {
            if (!name[2].isEmpty()) {
                jdbc.update("UPDATE employees.employees SET full_name = ? WHERE username = ?", name[2], name[1]);
            }
        }
        jdbc.execute(read("db/demo/demo_showcase.sql"));
    }

    /**
     * Deletes everything and loads the demo data again, in one transaction.
     *
     * @throws IllegalStateException if this database was not created by the demo
     */
    @Transactional
    public void reset() {
        Integer marker = jdbc.queryForObject("SELECT COUNT(*) FROM operations.demo_marker", Integer.class);
        if (!demo.loadData() || marker == null || marker != 1) {
            throw new IllegalStateException("This is not a demo database");
        }
        jdbc.execute("""
                DO $$ DECLARE tables text; extra text;
                BEGIN
                    FOR extra IN SELECT nspname FROM pg_namespace WHERE nspname ~ '^branch_[0-9]+$' AND nspname NOT IN ('branch_0', 'branch_1') LOOP
                        EXECUTE format('DROP SCHEMA %I CASCADE', extra);
                    END LOOP;
                    SELECT string_agg(format('%I.%I', schemaname, tablename), ', ') INTO tables FROM pg_tables
                    WHERE schemaname IN ('branch_0', 'branch_1', 'deliveries', 'employees', 'operations') AND tablename <> 'demo_marker';
                    EXECUTE 'TRUNCATE ' || tables || ' RESTART IDENTITY CASCADE';
                END $$""");
        load();
        jdbc.update("UPDATE operations.demo_marker SET loaded_at = now()");
    }

    private static String read(String resource) {
        try {
            return StreamUtils.copyToString(new ClassPathResource(resource).getInputStream(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
