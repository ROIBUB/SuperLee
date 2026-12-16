package config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.Properties;

@Configuration
public class SharedDatabaseConfig {

    @Bean(name = "sharedJdbcTemplate")
    public JdbcTemplate sharedJdbcTemplate() {
        try {
            Properties props = new Properties();
            props.load(SharedDatabaseConfig.class.getClassLoader().getResourceAsStream("db_shared.properties"));

            DriverManagerDataSource ds = new DriverManagerDataSource();
            ds.setDriverClassName(props.getProperty("db.driver"));
            ds.setUrl(props.getProperty("db.url"));
            ds.setUsername(props.getProperty("db.username"));
            ds.setPassword(props.getProperty("db.password"));

            return new JdbcTemplate(ds);
        } catch (Exception e) {
            throw new RuntimeException("Database initialization failed: " + e.getMessage(), e);
        }
    }
}
