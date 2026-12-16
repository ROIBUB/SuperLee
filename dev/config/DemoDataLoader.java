package config;

import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Fills an empty database with fictitious demo data. */
@Component
public class DemoDataLoader {
    private final JdbcTemplate jdbc;

    public DemoDataLoader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Does nothing if the database already has branches. Returns whether the data was loaded. */
    public boolean loadIfEmpty() {
        Integer branches = jdbc.queryForObject("SELECT COUNT(*) FROM employees.branches", Integer.class);
        if (branches != null && branches > 0) return false;

        // One multi-statement call, which PostgreSQL runs as a single transaction
        jdbc.execute(read("db/demo/demo_data.sql"));
        return true;
    }

    private static String read(String resource) {
        try {
            return StreamUtils.copyToString(new ClassPathResource(resource).getInputStream(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
