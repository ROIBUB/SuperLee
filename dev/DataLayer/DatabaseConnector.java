package DataLayer;

import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.util.PropertyPlaceholderHelper;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConnector {
    private static String url;
    private static String user;
    private static String password;
    private static DriverManagerDataSource dataSource;


    private DatabaseConnector() {}

    public static void initialize(String configFile) {
        try {
            Properties props = loadProperties(configFile);

            url      = props.getProperty("db.url");
            user     = props.getProperty("db.username");
            password = props.getProperty("db.password");

            dataSource = new DriverManagerDataSource();
            dataSource.setUrl(url);
            dataSource.setUsername(user);
            dataSource.setPassword(password);


            Class.forName("org.postgresql.Driver");

        } catch (Exception e) {
            System.err.println("Database initialization failed: " + e.getMessage());
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Loads a configuration file from the classpath and fills its ${NAME} placeholders
     * from the JVM system properties, the environment or a local .env file, in that order.
     */
    public static Properties loadProperties(String configFile) throws IOException {
        Properties props = new Properties();
        try (InputStream input = DatabaseConnector.class.getClassLoader().getResourceAsStream(configFile)) {
            if (input == null) {
                throw new IllegalArgumentException("Could not find file: " + configFile + " in classpath.");
            }
            props.load(input);
        }

        PropertyPlaceholderHelper placeholders = new PropertyPlaceholderHelper("${", "}", ":", false);
        for (String key : props.stringPropertyNames()) {
            props.setProperty(key, placeholders.replacePlaceholders(props.getProperty(key), DatabaseConnector::getSetting));
        }
        return props;
    }

    /** Returns a setting from the system properties, the environment or .env, or null if it is not defined. */
    public static String getSetting(String name) {
        if (System.getProperty(name) != null) return System.getProperty(name);
        if (System.getenv(name) != null) return System.getenv(name);

        Path envFile = Path.of(".env");
        if (!Files.exists(envFile)) return null;
        Properties env = new Properties();
        try (InputStream input = Files.newInputStream(envFile)) {
            env.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the .env file", e);
        }
        return env.getProperty(name);
    }

    public static Connection getConnection() throws SQLException {
        if (url == null || user == null || password == null) {
            throw new IllegalStateException("Database not initialized! Please call initialize() first.");
        }
        return DriverManager.getConnection(url, user, password);
    }
    public static DataSource getDataSource() {
        if (dataSource == null) {
            throw new IllegalStateException("DataSource not initialized. Call initialize() first.");
        }
        return dataSource;
    }


}
