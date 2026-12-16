package DataLayer;

import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;

/** Creates the stock tables of a new branch. Call it in the transaction that creates the branch. */
@Repository
public class BranchProvisioner {
    private final JdbcTemplate jdbc;

    public BranchProvisioner(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void provision(int branchId) {
        String schema = "branch_" + branchId;
        jdbc.execute("CREATE SCHEMA " + schema);
        jdbc.execute(tables().replace("${SCHEMA}", schema));
        for (DayOfWeek day : DayOfWeek.values()) {
            jdbc.update("INSERT INTO deliveries.estimate_weekly_weight (branch_id, day, total_weight) VALUES (?, ?, 0)", branchId, day.name());
        }
    }

    private static String tables() {
        try {
            return StreamUtils.copyToString(new ClassPathResource("db/branch_schema.sql").getInputStream(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
