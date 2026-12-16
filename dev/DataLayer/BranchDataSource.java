package DataLayer;

import org.springframework.jdbc.datasource.DelegatingDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Points every connection taken from the pool at the schema of the current branch.
 * Without a branch the stock tables are not visible, so a query cannot reach the wrong branch by accident.
 */
public class BranchDataSource extends DelegatingDataSource {

    public BranchDataSource(DataSource pool) {
        super(pool);
    }

    @Override
    public Connection getConnection() throws SQLException {
        Integer branch = BranchContext.get();
        Connection connection = super.getConnection();
        try (Statement statement = connection.createStatement()) {
            // The branch is an Integer, so the statement cannot carry foreign SQL
            statement.execute("SET search_path TO " + (branch == null ? "" : "branch_" + branch + ", ") + "deliveries, employees, public");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
        return connection;
    }
}
